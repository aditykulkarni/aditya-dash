package com.example.opendash.dash.nav

import com.example.opendash.google.GoogleManeuvers
import com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver as GManeuver
import org.junit.Assert.assertEquals
import org.junit.Test

/** Locks the turn-arrow codes sent to the dash's own turn widget (see DashGlyphs). */
class ManeuverDashCodeTest {

    private fun m(type: ManeuverType, exit: Int = 0) =
        Maneuver(type, "", GeoPoint(0.0, 0.0), 0.0, roundaboutExit = exit)

    @Test fun straightIs0x09_not0x0B() {
        assertEquals(0x09, m(ManeuverType.CONTINUE).dashCode)
        assertEquals(0x09, m(ManeuverType.DEPART).dashCode)
        assertEquals(0x09, m(ManeuverType.ARRIVE).dashCode)
    }

    @Test fun offlineTurns() {
        assertEquals(0x18, m(ManeuverType.TURN_LEFT).dashCode)
        assertEquals(0x18, m(ManeuverType.SLIGHT_LEFT).dashCode)
        assertEquals(0x17, m(ManeuverType.SHARP_LEFT).dashCode)
        assertEquals(0x14, m(ManeuverType.TURN_RIGHT).dashCode)
        assertEquals(0x14, m(ManeuverType.SHARP_RIGHT).dashCode)
        assertEquals(0x27, m(ManeuverType.SLIGHT_RIGHT).dashCode)
        assertEquals(0x1F, m(ManeuverType.KEEP_LEFT).dashCode)
        assertEquals(0x20, m(ManeuverType.KEEP_RIGHT).dashCode)
        assertEquals(0x1A, m(ManeuverType.UTURN).dashCode)
    }

    @Test fun roundaboutExits() {
        assertEquals(0x0A, m(ManeuverType.ROUNDABOUT, 0).dashCode)
        assertEquals(0x0B, m(ManeuverType.ROUNDABOUT, 1).dashCode)
        assertEquals(0x13, m(ManeuverType.ROUNDABOUT, 9).dashCode)
        assertEquals(0x0A, m(ManeuverType.ROUNDABOUT, 12).dashCode)
    }

    @Test fun osrmForkAndRampAreKeep_notTurn() {
        assertEquals(ManeuverType.KEEP_LEFT, ManeuverType.fromOsrm("fork", "slight left"))
        assertEquals(ManeuverType.KEEP_RIGHT, ManeuverType.fromOsrm("off ramp", "right"))
        assertEquals(ManeuverType.TURN_LEFT, ManeuverType.fromOsrm("turn", "left"))
    }

    @Test fun googleManeuvers() {
        assertEquals(0x09, GoogleManeuvers.dashCode(GManeuver.STRAIGHT))
        assertEquals(0x09, GoogleManeuvers.dashCode(GManeuver.DESTINATION))
        assertEquals(0x18, GoogleManeuvers.dashCode(GManeuver.TURN_LEFT))
        assertEquals(0x17, GoogleManeuvers.dashCode(GManeuver.TURN_SHARP_LEFT))
        assertEquals(0x14, GoogleManeuvers.dashCode(GManeuver.TURN_RIGHT))
        assertEquals(0x27, GoogleManeuvers.dashCode(GManeuver.TURN_SLIGHT_RIGHT))
        assertEquals(0x1F, GoogleManeuvers.dashCode(GManeuver.FORK_LEFT))
        assertEquals(0x20, GoogleManeuvers.dashCode(GManeuver.TURN_KEEP_RIGHT))
        assertEquals(0x1A, GoogleManeuvers.dashCode(GManeuver.TURN_U_TURN_CLOCKWISE))
        assertEquals(0x0D, GoogleManeuvers.dashCode(GManeuver.ROUNDABOUT_CLOCKWISE, 3))
        assertEquals(0x0A, GoogleManeuvers.dashCode(GManeuver.ROUNDABOUT_CLOCKWISE, null))
    }
}
