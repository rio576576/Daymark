package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.RollCallIdCardDesigns
import java.util.Locale

private enum class CardLayoutStyle {
    SLANTED_BANNER,
    DIAGONAL_SPLIT,
    HORIZON_WAVES,
    CORNER_FRAME,
    SIDE_PILLAR,
    CONCENTRIC_ARCS,
    PRISM_CLUSTER,
    VELOCITY_STRIPES
}

private data class CardPalette(
    val style: CardLayoutStyle,
    val surface: Color,
    val surfaceAlt: Color,
    val accent: Color,
    val accentDark: Color,
    val shardDark: Color,
    val isLight: Boolean
)

private val IdCardPalettes: List<CardPalette> = listOf(
    // 0..3: Slanted Banner + Faceted Angular Shards (crisp corporate ID look)
    CardPalette(CardLayoutStyle.SLANTED_BANNER, Color(0xFFF6F7FA), Color(0xFFECEFF4), Color(0xFF0072BD), Color(0xFF005593), Color(0xFF151C28), true),
    CardPalette(CardLayoutStyle.SLANTED_BANNER, Color(0xFF121211), Color(0xFF1D1B19), Color(0xFFD9A975), Color(0xFF9E6E3B), Color(0xFF2B241E), false),
    CardPalette(CardLayoutStyle.SLANTED_BANNER, Color(0xFFF5F7F5), Color(0xFFE7EDE8), Color(0xFF256B51), Color(0xFF184A38), Color(0xFF14211D), true),
    CardPalette(CardLayoutStyle.SLANTED_BANNER, Color(0xFFF9F6F6), Color(0xFFF0E8E8), Color(0xFFB8323B), Color(0xFF831F26), Color(0xFF23181A), true),

    // 4..7: Diagonal Split Chevron
    CardPalette(CardLayoutStyle.DIAGONAL_SPLIT, Color(0xFFF7F2EA), Color(0xFFEDE3D4), Color(0xFF9F6E3D), Color(0xFF6B4624), Color(0xFF1E1914), true),
    CardPalette(CardLayoutStyle.DIAGONAL_SPLIT, Color(0xFF11151E), Color(0xFF19202E), Color(0xFFCE9A64), Color(0xFF8E6033), Color(0xFF263042), false),
    CardPalette(CardLayoutStyle.DIAGONAL_SPLIT, Color(0xFFF7F3EF), Color(0xFFEDE5DC), Color(0xFFC45B3E), Color(0xFF8C3923), Color(0xFF221A17), true),
    CardPalette(CardLayoutStyle.DIAGONAL_SPLIT, Color(0xFFF2F5FA), Color(0xFFE3EAF4), Color(0xFF1C4F82), Color(0xFF123354), Color(0xFF121B28), true),

    // 8..11: Layered Horizon Waves
    CardPalette(CardLayoutStyle.HORIZON_WAVES, Color(0xFF161513), Color(0xFF221E1A), Color(0xFFD99A44), Color(0xFF996420), Color(0xFF33291E), false),
    CardPalette(CardLayoutStyle.HORIZON_WAVES, Color(0xFFF4F6F1), Color(0xFFE6ECE0), Color(0xFF4C7C59), Color(0xFF31543A), Color(0xFF1D2920), true),
    CardPalette(CardLayoutStyle.HORIZON_WAVES, Color(0xFFEDF1F7), Color(0xFFDCE4F0), Color(0xFF284880), Color(0xFF192F57), Color(0xFF141D2E), true),
    CardPalette(CardLayoutStyle.HORIZON_WAVES, Color(0xFF1A1214), Color(0xFF281A1E), Color(0xFFC86464), Color(0xFF8A3939), Color(0xFF362126), false),

    // 12..15: Corner Ribbon Frame + Micro Dot Grid
    CardPalette(CardLayoutStyle.CORNER_FRAME, Color(0xFFF9F6F1), Color(0xFFEFE9DF), Color(0xFFB56E42), Color(0xFF7D4523), Color(0xFF251E19), true),
    CardPalette(CardLayoutStyle.CORNER_FRAME, Color(0xFF0E0E0D), Color(0xFF191816), Color(0xFFD9B48C), Color(0xFF8E6D49), Color(0xFF2C261F), false),
    CardPalette(CardLayoutStyle.CORNER_FRAME, Color(0xFFF4F6FA), Color(0xFFE5EAF3), Color(0xFF1D629E), Color(0xFF123F68), Color(0xFF17202E), true),
    CardPalette(CardLayoutStyle.CORNER_FRAME, Color(0xFF141714), Color(0xFF1E241E), Color(0xFF8AA878), Color(0xFF566E49), Color(0xFF2B3529), false),

    // 16..19: Side Pillar Split
    CardPalette(CardLayoutStyle.SIDE_PILLAR, Color(0xFFF8F7F4), Color(0xFFECEAE2), Color(0xFFD4922A), Color(0xFF966114), Color(0xFF1F1D1A), true),
    CardPalette(CardLayoutStyle.SIDE_PILLAR, Color(0xFFF5F1EB), Color(0xFFE9E2D7), Color(0xFF6B4C35), Color(0xFF473121), Color(0xFF231B15), true),
    CardPalette(CardLayoutStyle.SIDE_PILLAR, Color(0xFF121619), Color(0xFF1B2226), Color(0xFF629B9E), Color(0xFF3E6A6D), Color(0xFF253238), false),
    CardPalette(CardLayoutStyle.SIDE_PILLAR, Color(0xFFF8F5F8), Color(0xFFECE5EC), Color(0xFF7D3456), Color(0xFF521E36), Color(0xFF26161F), true),

    // 20..23: Concentric Quarter Arcs
    CardPalette(CardLayoutStyle.CONCENTRIC_ARCS, Color(0xFF12110F), Color(0xFF1C1915), Color(0xFFCFA06A), Color(0xFF8F6538), Color(0xFF2D241A), false),
    CardPalette(CardLayoutStyle.CONCENTRIC_ARCS, Color(0xFFF5F7F3), Color(0xFFE5EBE1), Color(0xFF4A7B56), Color(0xFF2E5237), Color(0xFF1A2A1E), true),
    CardPalette(CardLayoutStyle.CONCENTRIC_ARCS, Color(0xFFF2F5F9), Color(0xFFE2E8F0), Color(0xFF244C7E), Color(0xFF163152), Color(0xFF131C2B), true),
    CardPalette(CardLayoutStyle.CONCENTRIC_ARCS, Color(0xFF1A1412), Color(0xFF271D1A), Color(0xFFD26B52), Color(0xFF94412E), Color(0xFF38241E), false),

    // 24..27: Prism Cluster
    CardPalette(CardLayoutStyle.PRISM_CLUSTER, Color(0xFF111112), Color(0xFF1A1A1D), Color(0xFFD8AF63), Color(0xFF977232), Color(0xFF2E2A22), false),
    CardPalette(CardLayoutStyle.PRISM_CLUSTER, Color(0xFFF5F6F8), Color(0xFFE6E9EF), Color(0xFF3D5673), Color(0xFF26384C), Color(0xFF1A212B), true),
    CardPalette(CardLayoutStyle.PRISM_CLUSTER, Color(0xFF121614), Color(0xFF1B231F), Color(0xFF86A684), Color(0xFF536B52), Color(0xFF26332A), false),
    CardPalette(CardLayoutStyle.PRISM_CLUSTER, Color(0xFFF8F5EF), Color(0xFFEDE6DA), Color(0xFFD1862E), Color(0xFF945916), Color(0xFF1A2333), true),

    // 28..31: Velocity Diagonal Stripes
    CardPalette(CardLayoutStyle.VELOCITY_STRIPES, Color(0xFF141311), Color(0xFF1F1D19), Color(0xFFD89B42), Color(0xFF96641F), Color(0xFF2E271E), false),
    CardPalette(CardLayoutStyle.VELOCITY_STRIPES, Color(0xFFF4F6FA), Color(0xFFE3E9F2), Color(0xFF174E8A), Color(0xFF0E3259), Color(0xFF141B29), true),
    CardPalette(CardLayoutStyle.VELOCITY_STRIPES, Color(0xFF181312), Color(0xFF241B19), Color(0xFFCD654F), Color(0xFF8F3E2D), Color(0xFF34221E), false),
    CardPalette(CardLayoutStyle.VELOCITY_STRIPES, Color(0xFFF4F7F5), Color(0xFFE3ECE7), Color(0xFF26614A), Color(0xFF163F2F), Color(0xFF14211C), true)
)

@Composable
fun RollCallStudentIdCard(
    studentName: String,
    institutionType: String,
    institutionName: String,
    gradeOrYear: String,
    idCode: String,
    designIndex: Int,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val safeIndex = designIndex.coerceIn(0, RollCallIdCardDesigns.lastIndex)
    AnimatedContent(
        targetState = safeIndex,
        transitionSpec = {
            (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow))) togetherWith
                (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
        },
        label = "daymark_id_card_design",
        modifier = modifier
    ) { idx ->
        VectorIdCardSurface(
            studentName = studentName,
            institutionType = institutionType,
            institutionName = institutionName,
            gradeOrYear = gradeOrYear,
            idCode = idCode,
            designIndex = idx,
            compact = compact
        )
    }
}

@Composable
private fun VectorIdCardSurface(
    studentName: String,
    institutionType: String,
    institutionName: String,
    gradeOrYear: String,
    idCode: String,
    designIndex: Int,
    compact: Boolean
) {
    val palette = IdCardPalettes[designIndex.coerceIn(0, IdCardPalettes.lastIndex)]
    val displayName = studentName.trim()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        .ifBlank { "Student Name" }
    val displayInstitution = institutionName.trim().ifBlank { institutionType }
    val displayBranch = gradeOrYear.trim().ifBlank { "$institutionType Student" }
    val displayId = idCode.ifBlank { "DM-26-NEW" }

    val cardHeight = if (compact) 174.dp else 218.dp
    val cornerRadius = if (compact) 18.dp else 22.dp

    val primaryInk = if (palette.isLight) Color(0xFF141820) else Color(0xFFF6F3ED)
    val secondaryInk = if (palette.isLight) Color(0xFF475161) else Color(0xFFD2CCC2)
    val subtleInk = if (palette.isLight) Color(0xFF697385) else Color(0xFFA29B90)
    val borderColor = if (palette.isLight) palette.accent.copy(alpha = 0.25f) else palette.accent.copy(alpha = 0.35f)
    val isBannerStyle = palette.style == CardLayoutStyle.SLANTED_BANNER

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = palette.surface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (palette.isLight) 4.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Crisp procedural geometric artwork (zero watermarks, sharp at every DPI)
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(palette.surface, palette.surfaceAlt),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                when (palette.style) {
                    CardLayoutStyle.SLANTED_BANNER -> drawSlantedBannerArt(palette)
                    CardLayoutStyle.DIAGONAL_SPLIT -> drawDiagonalSplitArt(palette)
                    CardLayoutStyle.HORIZON_WAVES -> drawHorizonWavesArt(palette)
                    CardLayoutStyle.CORNER_FRAME -> drawCornerFrameArt(palette)
                    CardLayoutStyle.SIDE_PILLAR -> drawSidePillarArt(palette)
                    CardLayoutStyle.CONCENTRIC_ARCS -> drawConcentricArcsArt(palette)
                    CardLayoutStyle.PRISM_CLUSTER -> drawPrismClusterArt(palette)
                    CardLayoutStyle.VELOCITY_STRIPES -> drawVelocityStripesArt(palette)
                }
            }

            // Content layout layered cleanly over vector geometry
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top brand row: Daymark logo + Card number pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 16.dp,
                            top = if (compact) 12.dp else 14.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.daymark_icon_art),
                            contentDescription = "Daymark",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (compact) 22.dp else 26.dp)
                                .clip(RoundedCornerShape(7.dp))
                        )
                        Text(
                            text = "Daymark",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.4.sp
                            ),
                            color = primaryInk
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (palette.isLight) Color(0xCCFFFFFF) else Color(0xA60F0F0F),
                        border = BorderStroke(
                            0.8.dp,
                            if (palette.isLight) palette.shardDark.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.2f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = if (palette.isLight) palette.accentDark else palette.accent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "NO. ${String.format(Locale.US, "%02d", designIndex + 1)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (palette.isLight) palette.shardDark else Color(0xFFF6F3ED),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Middle identity section
                if (isBannerStyle) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.74f)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Bold slanted ribbon wrapping the student's name — mirrors user's 4th card reference
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Text(
                                text = displayName,
                                style = (if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall).copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (palette.isLight) Color.White else Color(0xFF14110E),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(
                                    start = 18.dp,
                                    end = 28.dp,
                                    top = if (compact) 4.dp else 6.dp,
                                    bottom = if (compact) 4.dp else 6.dp
                                )
                            )
                        }
                        Column(
                            modifier = Modifier.padding(start = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = displayInstitution,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.accentDark.takeIf { palette.isLight } ?: palette.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = displayBranch,
                                style = MaterialTheme.typography.bodySmall,
                                color = secondaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .padding(start = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = displayName,
                            style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium).copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = primaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayInstitution,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (palette.isLight) palette.accentDark else palette.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayBranch,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Footer row: Student ID code + crisp deterministic QR code tile
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = 18.dp,
                            bottom = if (compact) 12.dp else 15.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "STUDENT ID",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                letterSpacing = 1.4.sp
                            ),
                            color = subtleInk
                        )
                        Text(
                            text = displayId,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = primaryInk
                        )
                    }

                    // Crisp framed QR-style matrix tile derived deterministically from the ID code
                    IdQrMatrixTile(
                        seed = "$displayId|$displayName",
                        fgColor = if (palette.isLight) palette.accentDark else palette.shardDark,
                        borderColor = palette.accent.copy(alpha = 0.4f),
                        tileSize = if (compact) 38.dp else 44.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun IdQrMatrixTile(
    seed: String,
    fgColor: Color,
    borderColor: Color,
    tileSize: Dp
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.size(tileSize)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val grid = 9
            val cell = size.width / grid
            val hash = seed.hashCode().toLong() and 0xFFFFFFFFL

            fun drawFinder(col: Int, row: Int) {
                drawRoundRect(
                    color = fgColor,
                    topLeft = Offset(col * cell, row * cell),
                    size = Size(cell * 3, cell * 3),
                    cornerRadius = CornerRadius(cell * 0.35f, cell * 0.35f)
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset((col + 0.55f) * cell, (row + 0.55f) * cell),
                    size = Size(cell * 1.9f, cell * 1.9f)
                )
                drawRect(
                    color = fgColor,
                    topLeft = Offset((col + 1f) * cell, (row + 1f) * cell),
                    size = Size(cell, cell)
                )
            }

            drawFinder(0, 0)
            drawFinder(6, 0)
            drawFinder(0, 6)

            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val inTopLeft = r < 3 && c < 3
                    val inTopRight = r < 3 && c >= 6
                    val inBottomLeft = r >= 6 && c < 3
                    if (inTopLeft || inTopRight || inBottomLeft) continue

                    val bitIdx = (r * 7 + c * 13 + (hash % 17).toInt()) % 31
                    val filled = ((hash xor (hash ushr 5) xor (r * 97L + c * 31L)) ushr bitIdx) and 1L == 1L
                    if (filled) {
                        drawRect(
                            color = fgColor,
                            topLeft = Offset(c * cell + cell * 0.08f, r * cell + cell * 0.08f),
                            size = Size(cell * 0.84f, cell * 0.84f)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSlantedBannerArt(p: CardPalette) {
    val w = size.width
    val h = size.height

    // Soft subtle diagonal tint across the card
    val subtleBand = Path().apply {
        moveTo(w * 0.32f, 0f)
        lineTo(w * 0.55f, 0f)
        lineTo(w * 0.72f, h)
        lineTo(w * 0.49f, h)
        close()
    }
    drawPath(subtleBand, color = p.accent.copy(alpha = if (p.isLight) 0.05f else 0.08f))

    // Offset crisp hairline frame echoing the slanted ribbon
    val outlinePath = Path().apply {
        moveTo(w * 0.08f, h * 0.48f)
        lineTo(w * 0.13f, h * 0.62f)
        lineTo(w * 0.80f, h * 0.62f)
    }
    drawPath(outlinePath, color = p.accent.copy(alpha = 0.55f), style = Stroke(width = 1.2.dp.toPx()))

    // Main slanted banner ribbon behind the student name
    val ribbonTop = h * 0.33f
    val ribbonBottom = h * 0.54f
    val ribbonPath = Path().apply {
        moveTo(0f, ribbonTop)
        lineTo(w * 0.66f, ribbonTop)
        lineTo(w * 0.72f, ribbonBottom)
        lineTo(0f, ribbonBottom)
        close()
    }
    drawPath(
        path = ribbonPath,
        brush = Brush.horizontalGradient(
            colors = listOf(p.accentDark, p.accent)
        )
    )

    // Bold dark angular polygon on upper-right
    val topDarkShard = Path().apply {
        moveTo(w * 0.72f, 0f)
        lineTo(w, 0f)
        lineTo(w, h * 0.44f)
        lineTo(w * 0.82f, h * 0.38f)
        close()
    }
    drawPath(topDarkShard, color = p.shardDark)

    // Bright accent triangular shard slicing diagonally
    val accentMidShard = Path().apply {
        moveTo(w * 0.96f, 0f)
        lineTo(w, h * 0.05f)
        lineTo(w, h * 0.46f)
        lineTo(w * 0.77f, h * 0.67f)
        close()
    }
    drawPath(
        path = accentMidShard,
        brush = Brush.linearGradient(
            colors = listOf(p.accent, p.accentDark),
            start = Offset(w * 0.95f, 0f),
            end = Offset(w * 0.77f, h * 0.68f)
        )
    )

    // Bottom dark corner shard anchoring the right edge
    val bottomDarkShard = Path().apply {
        moveTo(w, h * 0.38f)
        lineTo(w, h)
        lineTo(w * 0.86f, h)
        lineTo(w * 0.77f, h * 0.67f)
        close()
    }
    drawPath(bottomDarkShard, color = p.shardDark)

    // Crisp lower accent wedge
    val bottomAccentWedge = Path().apply {
        moveTo(w * 0.77f, h * 0.67f)
        lineTo(w * 0.92f, h * 0.83f)
        lineTo(w * 0.88f, h)
        close()
    }
    drawPath(bottomAccentWedge, color = p.accent.copy(alpha = 0.88f))
}

private fun DrawScope.drawDiagonalSplitArt(p: CardPalette) {
    val w = size.width
    val h = size.height

    val rightPanel = Path().apply {
        moveTo(w * 0.76f, 0f)
        lineTo(w, 0f)
        lineTo(w, h)
        lineTo(w * 0.60f, h)
        close()
    }
    drawPath(rightPanel, color = p.shardDark.copy(alpha = 0.14f))

    val sharpSlice = Path().apply {
        moveTo(w * 0.84f, 0f)
        lineTo(w * 0.89f, 0f)
        lineTo(w * 0.72f, h)
        lineTo(w * 0.67f, h)
        close()
    }
    drawPath(sharpSlice, color = p.accent)

    val outerCap = Path().apply {
        moveTo(w * 0.89f, 0f)
        lineTo(w, 0f)
        lineTo(w, h)
        lineTo(w * 0.72f, h)
        close()
    }
    drawPath(outerCap, color = p.shardDark)

    val bottomFold = Path().apply {
        moveTo(w * 0.76f, h * 0.55f)
        lineTo(w, h * 0.36f)
        lineTo(w, h)
        close()
    }
    drawPath(bottomFold, color = p.accent.copy(alpha = 0.25f))
}

private fun DrawScope.drawHorizonWavesArt(p: CardPalette) {
    val w = size.width
    val h = size.height

    val wave1 = Path().apply {
        moveTo(w * 0.52f, h)
        cubicTo(w * 0.64f, h * 0.62f, w * 0.82f, h * 0.78f, w, h * 0.18f)
        lineTo(w, h)
        close()
    }
    drawPath(wave1, color = p.accent.copy(alpha = 0.26f))

    val wave2 = Path().apply {
        moveTo(w * 0.66f, h)
        cubicTo(w * 0.76f, h * 0.72f, w * 0.88f, h * 0.80f, w, h * 0.42f)
        lineTo(w, h)
        close()
    }
    drawPath(wave2, color = p.accentDark)

    val topRibbon = Path().apply {
        moveTo(w * 0.58f, 0f)
        quadraticTo(w * 0.84f, h * 0.24f, w, h * 0.08f)
        lineTo(w, 0f)
        close()
    }
    drawPath(topRibbon, color = p.accent)
}

private fun DrawScope.drawCornerFrameArt(p: CardPalette) {
    val w = size.width
    val h = size.height

    // Subtle micro-dot grid in upper-right corner
    val spacing = 12.dp.toPx()
    for (row in 0..5) {
        for (col in 0..7) {
            val x = w - 20.dp.toPx() - col * spacing
            val y = 18.dp.toPx() + row * spacing
            drawCircle(
                color = p.accent.copy(alpha = 0.18f - row * 0.02f),
                radius = 1.6.dp.toPx(),
                center = Offset(x, y)
            )
        }
    }

    // Crisp architectural inset frame lines
    drawLine(
        color = p.accent.copy(alpha = 0.5f),
        start = Offset(14.dp.toPx(), 10.dp.toPx()),
        end = Offset(w * 0.55f, 10.dp.toPx()),
        strokeWidth = 2.dp.toPx()
    )

    // Geometric corner wedge bottom-right
    val wedge = Path().apply {
        moveTo(w, h * 0.34f)
        lineTo(w, h)
        lineTo(w * 0.68f, h)
        close()
    }
    drawPath(wedge, color = p.shardDark)

    val wedgeAccent = Path().apply {
        moveTo(w, h * 0.54f)
        lineTo(w, h)
        lineTo(w * 0.80f, h)
        close()
    }
    drawPath(wedgeAccent, color = p.accent)
}

private fun DrawScope.drawSidePillarArt(p: CardPalette) {
    val w = size.width
    val h = size.height

    // Left vertical slim accent bar
    drawRect(
        color = p.accent,
        topLeft = Offset.Zero,
        size = Size(8.dp.toPx(), h)
    )

    // Right contrast pillar
    val pillarLeft = w * 0.78f
    drawRect(
        color = p.shardDark,
        topLeft = Offset(pillarLeft, 0f),
        size = Size(w - pillarLeft, h)
    )
    drawRect(
        color = p.accent.copy(alpha = 0.88f),
        topLeft = Offset(pillarLeft - 4.dp.toPx(), 0f),
        size = Size(4.dp.toPx(), h)
    )

    // Diagonal highlight cut inside right pillar
    val cut = Path().apply {
        moveTo(pillarLeft, h * 0.32f)
        lineTo(w, h * 0.14f)
        lineTo(w, h * 0.44f)
        lineTo(pillarLeft, h * 0.62f)
        close()
    }
    drawPath(cut, color = p.accent.copy(alpha = 0.22f))
}

private fun DrawScope.drawConcentricArcsArt(p: CardPalette) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.98f, h * 0.95f)

    drawCircle(color = p.accent.copy(alpha = 0.12f), radius = h * 1.15f, center = center)
    drawCircle(color = p.accent.copy(alpha = 0.22f), radius = h * 0.88f, center = center)
    drawCircle(color = p.accent.copy(alpha = 0.36f), radius = h * 0.62f, center = center)
    drawCircle(color = p.shardDark, radius = h * 0.38f, center = center)
    drawCircle(
        color = p.accent,
        radius = h * 0.76f,
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
    )
}

private fun DrawScope.drawPrismClusterArt(p: CardPalette) {
    val w = size.width
    val h = size.height

    val t1 = Path().apply {
        moveTo(w * 0.70f, 0f)
        lineTo(w, 0f)
        lineTo(w * 0.84f, h * 0.50f)
        close()
    }
    drawPath(t1, color = p.accent)

    val t2 = Path().apply {
        moveTo(w, 0f)
        lineTo(w, h * 0.66f)
        lineTo(w * 0.84f, h * 0.50f)
        close()
    }
    drawPath(t2, color = p.shardDark)

    val t3 = Path().apply {
        moveTo(w * 0.62f, h)
        lineTo(w * 0.84f, h * 0.50f)
        lineTo(w * 0.94f, h)
        close()
    }
    drawPath(t3, color = p.accentDark.copy(alpha = 0.85f))

    val t4 = Path().apply {
        moveTo(w * 0.84f, h * 0.50f)
        lineTo(w, h * 0.66f)
        lineTo(w, h)
        lineTo(w * 0.94f, h)
        close()
    }
    drawPath(t4, color = p.accent.copy(alpha = 0.5f))
}

private fun DrawScope.drawVelocityStripesArt(p: CardPalette) {
    val w = size.width
    val h = size.height

    fun stripe(startX: Float, widthFrac: Float, color: Color) {
        val path = Path().apply {
            moveTo(w * startX, 0f)
            lineTo(w * (startX + widthFrac), 0f)
            lineTo(w * (startX + widthFrac - 0.16f), h)
            lineTo(w * (startX - 0.16f), h)
            close()
        }
        drawPath(path, color = color)
    }

    stripe(0.76f, 0.04f, p.accent.copy(alpha = 0.45f))
    stripe(0.82f, 0.06f, p.accent)
    stripe(0.90f, 0.16f, p.shardDark)
}
