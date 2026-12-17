package com.example.opendash.dash.nav

import com.example.opendash.dash.protocol.DashGlyphs

/** Turn types for the offline (OSRM) route. [Maneuver.dashCode] maps each to the dash's arrow. */
enum class ManeuverType { CONTINUE, TURN_LEFT, TURN_RIGHT, SLIGHT_LEFT, SLIGHT_RIGHT,
    SHARP_LEFT, SHARP_RIGHT, UTURN, ROUNDABOUT, DEPART, ARRIVE,
    /** Fork / merge / ramp: bear onto a branch. The dash has its own keep arrows for these. */
    KEEP_LEFT, KEEP_RIGHT;

    companion object {
        /** Map an OSRM step maneuver (type + modifier) to our enum. */
        fun fromOsrm(type: String?, modifier: String?): ManeuverType = when (type) {
            "depart"   -> DEPART
            "arrive"   -> ARRIVE
            "roundabout", "rotary" -> ROUNDABOUT
            "fork", "merge", "on ramp", "off ramp" ->
                when (modifier) {
                    "left", "slight left", "sharp left"    -> KEEP_LEFT
                    "right", "slight right", "sharp right" -> KEEP_RIGHT
                    "uturn"                                 -> UTURN
                    else                                    -> CONTINUE
                }
            "end of road", "turn", "new name", "continue" ->
                when (modifier) {
                    "left"         -> TURN_LEFT
                    "right"        -> TURN_RIGHT
                    "slight left"  -> SLIGHT_LEFT
                    "slight right" -> SLIGHT_RIGHT
                    "sharp left"   -> SHARP_LEFT
                    "sharp right"  -> SHARP_RIGHT
                    "uturn"        -> UTURN
                    else           -> CONTINUE
                }
            else -> CONTINUE
        }
    }
}

/** One routing instruction located at a point along the geometry. */
data class Maneuver(
    val type: ManeuverType,
    val instruction: String,
    val location: GeoPoint,
    /** Cumulative distance (m) from the route start to this maneuver's location. */
    val cumulativeMeters: Double,
    /** Roundabout exit number from OSRM (`maneuver.exit`); 0 when unknown or not a roundabout. */
    val roundaboutExit: Int = 0,
) {
    /** Arrow code for the dash's own turn widget (see [DashGlyphs]). */
    val dashCode: Int get() = when (type) {
        ManeuverType.CONTINUE, ManeuverType.DEPART, ManeuverType.ARRIVE -> DashGlyphs.STRAIGHT
        ManeuverType.TURN_RIGHT, ManeuverType.SHARP_RIGHT -> DashGlyphs.TURN_RIGHT
        ManeuverType.TURN_LEFT, ManeuverType.SLIGHT_LEFT  -> DashGlyphs.TURN_LEFT
        ManeuverType.SHARP_LEFT   -> DashGlyphs.SHARP_LEFT
        ManeuverType.SLIGHT_RIGHT -> DashGlyphs.SLIGHT_RIGHT
        ManeuverType.KEEP_LEFT    -> DashGlyphs.KEEP_LEFT
        ManeuverType.KEEP_RIGHT   -> DashGlyphs.KEEP_RIGHT
        ManeuverType.UTURN        -> DashGlyphs.U_TURN
        ManeuverType.ROUNDABOUT   -> DashGlyphs.roundaboutExit(roundaboutExit)
    }
}

/** A computed road route from origin to destination. */
data class Route(
    val geometry: List<GeoPoint>,
    val maneuvers: List<Maneuver>,
    val totalMeters: Double,
    val totalSeconds: Double,
    /** Cumulative distance (m) at each geometry vertex — same length as [geometry]. */
    val cumulative: DoubleArray,
) {
    val destination: GeoPoint? get() = geometry.lastOrNull()
}
