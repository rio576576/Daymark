package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Pure OLED Black & Warm Obsidian Neutrals (zero blue, purple, violet, or neon)
val ObsidianBlack = Color(0xFF000000)
val CharcoalBase = Color(0xFF0B0A09)
val EspressoLow = Color(0xFF12100E)
val EspressoMid = Color(0xFF191613)
val EspressoHigh = Color(0xFF231F1B)
val EspressoHighest = Color(0xFF2E2924)

val BoneWhite = Color(0xFFEDE8E1)
val StoneMuted = Color(0xFFA89F94)
val StoneSubtle = Color(0xFF7D7469)
val TaupeOutline = Color(0xFF474038)
val UmberDivider = Color(0xFF28231E)

// Warm Sand / Ochre Amber (Primary)
val WarmSand = Color(0xFFD4A373)
val WarmSandDeep = Color(0xFF3A2A1A)
val WarmSandSoft = Color(0xFFF2D5B8)
val OnWarmSand = Color(0xFF1A1208)

// Muted Sage / Moss Green (Secondary — Present & Synced)
val MossSage = Color(0xFF8FA888)
val MossSageDeep = Color(0xFF1E2B1C)
val MossSageSoft = Color(0xFFC6DAC0)
val OnMossSage = Color(0xFF111A0F)

// Muted Terracotta Gold (Tertiary — Late)
val TerracottaGold = Color(0xFFC98A4B)
val TerracottaDeep = Color(0xFF362411)
val TerracottaSoft = Color(0xFFEED0AE)
val OnTerracotta = Color(0xFF1E1306)

// Muted Brick Clay Red (Error — Absent & Failed)
val BrickClay = Color(0xFFC76759)
val BrickClayDeep = Color(0xFF3B1813)
val BrickClaySoft = Color(0xFFEFC1BA)
val OnBrickClay = Color(0xFF230A07)

// Warm Taupe Sand (Excused status)
val SandTaupe = Color(0xFFA89984)
val SandTaupeDeep = Color(0xFF2B251F)
val SandTaupeSoft = Color(0xFFDDD2C3)

// Class accent options mapped to warm earth tones only
val ClassAccentSand = WarmSand
val ClassAccentSage = MossSage
val ClassAccentTerracotta = TerracottaGold
val ClassAccentClay = BrickClay
val ClassAccentStone = SandTaupe

fun classAccentColor(accentKey: String): Color = when (accentKey) {
    "sage" -> ClassAccentSage
    "terracotta" -> ClassAccentTerracotta
    "clay" -> ClassAccentClay
    "stone" -> ClassAccentStone
    else -> ClassAccentSand
}
