package com.example.opendash.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import com.example.opendash.util.DebugLog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MediaInfoProvider(private val context: Context) {
    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying = _nowPlaying.asStateFlow()

    private val sessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(context, OpenDashNotificationListener::class.java)
    private var controller: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() = rebind()
    }

    private val sessionsCallback = MediaSessionManager.OnActiveSessionsChangedListener(::bind)

    fun start() {
        if (!isAccessGranted(context)) {
            DebugLog.i(TAG) { "Notification access unavailable; media forwarding is disabled" }
            return
        }
        runCatching {
            sessionManager?.addOnActiveSessionsChangedListener(sessionsCallback, listenerComponent)
            bind(sessionManager?.getActiveSessions(listenerComponent))
        }.onFailure { DebugLog.w(TAG) { "Media session binding failed: ${it.javaClass.simpleName}" } }
    }

    /** Look again for the best player, e.g. after ours went away or another started. */
    fun rebind() {
        if (!isAccessGranted(context)) { bind(null); return }
        runCatching { bind(sessionManager?.getActiveSessions(listenerComponent)) }
            .onFailure { bind(null) }
    }

    fun stop() {
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsCallback) }
        controller?.unregisterCallback(controllerCallback)
        controller = null
        sawMusic = false
        _nowPlaying.value = null
    }

    /**
     * Transport controls. With notification access we talk to the active player
     * directly; without it we send the same media-button press a headset would, so
     * these still work in the build without notification access.
     */
    fun skipNext(): Boolean = control(android.view.KeyEvent.KEYCODE_MEDIA_NEXT) { it.skipToNext() }
    fun skipPrevious(): Boolean = control(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS) { it.skipToPrevious() }
    fun pause(): Boolean = control(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE) { it.pause() }
    fun play(): Boolean = control(android.view.KeyEvent.KEYCODE_MEDIA_PLAY) { it.play() }

    /** Play if paused, pause if playing. Returns true when music is now playing. */
    fun togglePlayPause(): Boolean {
        val c = controller
        if (c == null) {
            val wasPlaying = isMusicActive()
            mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            sawMusic = true
            return !wasPlaying
        }
        val playing = c.playbackState?.state == PlaybackState.STATE_PLAYING
        val sent = runCatching { if (playing) c.transportControls.pause() else c.transportControls.play() }.isSuccess
        // A player that ignores its session (or has gone) still answers the headset key.
        if (!sent) mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        return !playing
    }

    /** True while any app is playing audio, with or without notification access. */
    fun isMusicActive(): Boolean {
        controller?.playbackState?.state?.let { return it == PlaybackState.STATE_PLAYING }
        return context.getSystemService(android.media.AudioManager::class.java)?.isMusicActive == true
    }

    /** Music has been heard this session, so the joystick should steer it. */
    @Volatile private var sawMusic = false
    private var audioSeconds = 0

    /**
     * Called about once a second while streaming.
     *
     * With notification access: if some app is playing but the player we hold is not,
     * switch to the one that is (otherwise play/pause and skip go to the wrong app).
     *
     * Without it there is no title to read, so the dash never learns that music exists
     * and its own music screen says "start media from phone". Once music has played,
     * publish a plain "Phone music" card so the dash and the joystick treat music as
     * present.
     */
    fun poll() {
        val am = context.getSystemService(android.media.AudioManager::class.java)
        val audioPlaying = am?.isMusicActive == true
        val c = controller
        if (c != null) {
            if (audioPlaying && c.playbackState?.state != PlaybackState.STATE_PLAYING) rebind()
            return
        }
        if (isAccessGranted(context) && audioPlaying) { rebind(); if (controller != null) return }
        // Spoken turn prompts also count as "music", so wait for ~6 s of sound first.
        audioSeconds = if (audioPlaying) audioSeconds + 1 else 0
        if (audioSeconds >= 6) sawMusic = true
        val next = if (sawMusic) NowPlaying(if (audioPlaying) "Phone music" else "Music paused", "", "", placeholder = true) else null
        if (_nowPlaying.value != next) _nowPlaying.value = next
    }

    private fun control(key: Int, direct: (MediaController.TransportControls) -> Unit): Boolean {
        val c = controller
        return if (c != null) runCatching { direct(c.transportControls); true }.getOrElse { mediaKey(key) }
        else mediaKey(key)
    }

    private fun mediaKey(key: Int): Boolean = runCatching {
        val am = context.getSystemService(android.media.AudioManager::class.java) ?: return false
        am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, key))
        am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, key))
        true
    }.getOrDefault(false)

    /** Nudge the media volume by [steps] (negative = quieter). */
    fun volume(steps: Int) {
        val am = context.getSystemService(android.media.AudioManager::class.java) ?: return
        val dir = if (steps >= 0) android.media.AudioManager.ADJUST_RAISE else android.media.AudioManager.ADJUST_LOWER
        repeat(kotlin.math.abs(steps)) {
            runCatching { am.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, dir, 0) }
        }
    }

    private fun bind(sessions: List<MediaController>?) {
        // Prefer the player that is actually playing: the first session can be an idle
        // app (a podcast app, YouTube) that then swallows every play/pause.
        val next = sessions?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions?.firstOrNull()
        if (next?.sessionToken == controller?.sessionToken) {
            publish()
            return
        }
        controller?.unregisterCallback(controllerCallback)
        controller = next
        controller?.registerCallback(controllerCallback)
        publish()
    }

    private fun publish() {
        val metadata = controller?.metadata ?: run {
            _nowPlaying.value = null
            return
        }
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
        if (title.isBlank() && artist.isBlank()) {
            _nowPlaying.value = null
            return
        }
        val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        _nowPlaying.value = NowPlaying(title, album, artist, art)
    }

    companion object {
        private const val TAG = "MediaInfoProvider"

        fun isAccessGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ) ?: return false
            return enabled.split(':').any { it.contains(context.packageName) }
        }

        fun accessSettingsIntent(): Intent =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
