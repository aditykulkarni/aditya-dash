package com.example.opendash.ui.theme

import androidx.compose.ui.graphics.Color

// Graphite ramp, read off the Himalayan's own cluster: grey plastic, white numerals,
// and one amber tell-tale lamp. Surfaces stay neutral; amber is only for "the dash is
// live", the route line and the rider marker. Text roles keep 4.5:1 or better on Surf2
// so screens stay readable in direct sun.
val Bg0 = Color(0xFF0F0F10)
val Bg1 = Color(0xFF141415)
val Surf1 = Color(0xFF19191B)
val Surf2 = Color(0xFF232325)
val Surf3 = Color(0xFF2C2C2F)

// "Gold" names kept so existing call sites compile; the value is the tell-tale amber.
val Gold = Color(0xFFF0A23A)
val GoldBright = Color(0xFFF6BD6E)
val GoldDeep = Color(0xFFC07F22)
// Former tinted washes are neutral now: a raised surface and a hairline.
val GoldTint = Surf2
val GoldTint2 = Color(0x1AEDEDED)
val GoldGlow = Color(0x00000000)
val OnGold = Color(0xFF141415)

val TextHi = Color(0xFFEDEDED)
val TextMid = Color(0xFFA1A1A6)
val TextLo = Color(0xFF8A8A90)

val Line = Color(0x1AEDEDED)
val Line2 = Color(0x14EDEDED)
val Line3 = Color(0x24EDEDED)
val MapBase = Color(0xFF15181A)
val Offline = Color(0xFF8A8A90)

val Alert = Color(0xFFE5484D)
val Warn = Color(0xFFE6B450)
val Danger = Color(0xFFE5484D)
val Ok = Color(0xFF4CC38A)
