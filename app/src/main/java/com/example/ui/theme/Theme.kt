package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private fun buildRollCallScheme(accentKey: String) = darkColorScheme(
    primary = classAccentColor(accentKey),
    onPrimary = when (accentKey) {
        "sage" -> OnMossSage
        "terracotta" -> OnTerracotta
        "clay" -> OnBrickClay
        "stone" -> Color(0xFF17130F)
        else -> OnWarmSand
    },
    primaryContainer = when (accentKey) {
        "sage" -> MossSageDeep
        "terracotta" -> TerracottaDeep
        "clay" -> BrickClayDeep
        "stone" -> SandTaupeDeep
        else -> WarmSandDeep
    },
    onPrimaryContainer = when (accentKey) {
        "sage" -> MossSageSoft
        "terracotta" -> TerracottaSoft
        "clay" -> BrickClaySoft
        "stone" -> SandTaupeSoft
        else -> WarmSandSoft
    },
    secondary = MossSage,
    onSecondary = OnMossSage,
    secondaryContainer = MossSageDeep,
    onSecondaryContainer = MossSageSoft,
    tertiary = TerracottaGold,
    onTertiary = OnTerracotta,
    tertiaryContainer = TerracottaDeep,
    onTertiaryContainer = TerracottaSoft,
    error = BrickClay,
    onError = OnBrickClay,
    errorContainer = BrickClayDeep,
    onErrorContainer = BrickClaySoft,
    background = ObsidianBlack,
    onBackground = BoneWhite,
    surface = CharcoalBase,
    onSurface = BoneWhite,
    surfaceVariant = EspressoMid,
    onSurfaceVariant = StoneMuted,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = EspressoLow,
    surfaceContainer = EspressoMid,
    surfaceContainerHigh = EspressoHigh,
    surfaceContainerHighest = EspressoHighest,
    outline = TaupeOutline,
    outlineVariant = UmberDivider
)

val RollCallShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MyApplicationTheme(
    accentKey: String = "sand",
    content: @Composable () -> Unit
) {
    // Dynamic wallpaper color is intentionally disabled so no blue/purple/violet/neon hues appear.
    MaterialTheme(
        colorScheme = buildRollCallScheme(accentKey),
        typography = Typography,
        shapes = RollCallShapes,
        content = content
    )
}
