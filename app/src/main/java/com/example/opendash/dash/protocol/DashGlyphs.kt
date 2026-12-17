package com.example.opendash.dash.protocol

/**
 * Turn arrow codes for the dash's own turn widget (TLV 05 02, `t3c.g`).
 *
 * Source: the recon-dash project's glyph probe on firmware 11.63, which sent every code
 * 0x00..0x40 and recorded the arrow the dash drew (recon-dash `dash/nav/Route.kt`,
 * `ManeuverDashCodeTest.kt`). Not yet confirmed on this bike: check each arrow on the
 * first ride.
 *
 * Note 0x0B, long used here as "continue", is really roundabout exit 1. Straight is 0x09.
 */
object DashGlyphs {
    const val STRAIGHT = 0x09
    const val ROUNDABOUT = 0x0A          // roundabout, exit unknown
    private const val ROUNDABOUT_EXIT_BASE = 0x0A  // exit N (1..9) = 0x0A + N → 0x0B..0x13
    const val TURN_RIGHT = 0x14          // also sharp right; no separate sharp-right arrow
    const val SHARP_LEFT = 0x17
    const val TURN_LEFT = 0x18           // also slight left; no near slight-left arrow found
    const val U_TURN = 0x1A
    const val KEEP_LEFT = 0x1F
    const val KEEP_RIGHT = 0x20
    const val SLIGHT_RIGHT = 0x27

    /** Roundabout arrow for exit [exit] (1..9); anything else gets the generic roundabout. */
    fun roundaboutExit(exit: Int?): Int =
        if (exit != null && exit in 1..9) ROUNDABOUT_EXIT_BASE + exit else ROUNDABOUT
}
