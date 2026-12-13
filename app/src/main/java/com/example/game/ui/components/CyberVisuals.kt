package com.example.game.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RamenDining
import androidx.compose.material.icons.filled.SetMeal
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.model.Faction
import com.example.game.model.Flavor
import com.example.ui.theme.BrawlCrimson
import com.example.ui.theme.CoolingIce
import com.example.ui.theme.DogAmber
import com.example.ui.theme.DogGunmetal
import com.example.ui.theme.GhostViolet
import com.example.ui.theme.GhostWhite
import com.example.ui.theme.GossipGold
import com.example.ui.theme.HairlineNeonRim
import com.example.ui.theme.MidnightObsidian
import com.example.ui.theme.RainWetSlate
import com.example.ui.theme.SavoryGold
import com.example.ui.theme.SpicyCoral
import com.example.ui.theme.TruceBlue
import com.example.ui.theme.UmamiOrchid
import com.example.ui.theme.ViperCyan
import com.example.ui.theme.ViperMagenta
import com.example.ui.theme.WildcardLime
import kotlin.math.cos
import kotlin.math.sin

fun factionPrimaryColor(faction: Faction): Color = when (faction) {
    Faction.NEON_VIPERS -> ViperCyan
    Faction.IRON_DOGS -> DogAmber
    Faction.GHOST_CARTEL -> GhostViolet
}

fun factionSecondaryColor(faction: Faction): Color = when (faction) {
    Faction.NEON_VIPERS -> ViperMagenta
    Faction.IRON_DOGS -> DogGunmetal
    Faction.GHOST_CARTEL -> GhostWhite
}

fun flavorColor(flavor: Flavor): Color = when (flavor) {
    Flavor.SPICY -> SpicyCoral
    Flavor.SAVORY -> SavoryGold
    Flavor.UMAMI -> UmamiOrchid
    Flavor.WILDCARD -> WildcardLime
    Flavor.COOLING -> CoolingIce
    Flavor.TRUCE -> TruceBlue
    Flavor.PLAIN -> Color(0xFFB4C0D8)
}

fun flavorIcon(flavor: Flavor): ImageVector = when (flavor) {
    Flavor.SPICY -> Icons.Filled.Whatshot
    Flavor.SAVORY -> Icons.Filled.SetMeal
    Flavor.UMAMI -> Icons.Filled.Spa
    Flavor.WILDCARD -> Icons.Filled.AutoAwesome
    Flavor.COOLING -> Icons.Filled.AcUnit
    Flavor.TRUCE -> Icons.Filled.Handshake
    Flavor.PLAIN -> Icons.Filled.RamenDining
}

/**
 * Rain-slicked cyberpunk neon noir ambient Canvas.
 * Uses pre-allocated fixed rain drop pool (zero per-frame allocations)
 * and disables animated particles cleanly in Battery Saver (lowVfx) mode.
 */
@Composable
fun RainNoirBackground(
    lowVfx: Boolean,
    modifier: Modifier = Modifier
) {
    val dropPool = remember {
        // Fixed 28-streak pool completely separate from gameplay SeededRng
        Array(28) { idx ->
            val xFrac = ((idx * 37 + 13) % 100) / 100f
            val yOffset = ((idx * 53 + 7) % 100) / 100f
            val length = 18f + (idx % 4) * 9f
            val isCyan = idx % 3 != 0
            RainStreak(xFrac, yOffset, length, isCyan)
        }
    }

    val phase = if (!lowVfx) {
        val transition = rememberInfiniteTransition(label = "noir_rain")
        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rain_phase"
        )
        p
    } else {
        0f
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(MidnightObsidian, RainWetSlate, MidnightObsidian)
            )
        )
        // Subtle neon puddle reflections along top & bottom edges
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ViperCyan.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.12f),
                radius = size.width * 0.65f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ViperMagenta.copy(alpha = 0.07f), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.78f),
                radius = size.width * 0.65f
            )
        )

        if (!lowVfx) {
            for (drop in dropPool) {
                val yNorm = (drop.yOffset + phase) % 1f
                val startX = drop.xFrac * size.width
                val startY = yNorm * size.height
                drawLine(
                    color = if (drop.isCyan) ViperCyan.copy(alpha = 0.13f) else ViperMagenta.copy(alpha = 0.10f),
                    start = Offset(startX, startY),
                    end = Offset(startX - 4f, startY + drop.length),
                    strokeWidth = 1.5f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private data class RainStreak(
    val xFrac: Float,
    val yOffset: Float,
    val length: Float,
    val isCyan: Boolean
)

/**
 * Distinct colorblind-safe silhouette & emblem per faction:
 * - Neon Vipers : Hexagonal frame + Fang sigil
 * - Iron Dogs   : Heavy square frame + Gear-tooth sigil
 * - Ghost Cartel: Diamond frame + Skull-mask sigil
 */
@Composable
fun FactionEmblemCanvas(
    faction: Faction,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    isBoss: Boolean = false
) {
    val primary = factionPrimaryColor(faction)
    val secondary = factionSecondaryColor(faction)
    val rimColor = if (isBoss) GossipGold else primary

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.44f

        when (faction) {
            Faction.NEON_VIPERS -> {
                // Hexagonal frame
                val hex = Path().apply {
                    for (i in 0 until 6) {
                        val angle = Math.toRadians((60 * i - 30).toDouble())
                        val px = cx + r * cos(angle).toFloat()
                        val py = cy + r * sin(angle).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(hex, color = MidnightObsidian)
                drawPath(hex, color = rimColor, style = Stroke(width = if (isBoss) 3.2f else 2.2f))
                // Twin fang emblem
                val leftFang = Path().apply {
                    moveTo(cx - r * 0.42f, cy - r * 0.25f)
                    lineTo(cx - r * 0.18f, cy + r * 0.46f)
                    lineTo(cx - r * 0.06f, cy - r * 0.25f)
                    close()
                }
                val rightFang = Path().apply {
                    moveTo(cx + r * 0.06f, cy - r * 0.25f)
                    lineTo(cx + r * 0.18f, cy + r * 0.46f)
                    lineTo(cx + r * 0.42f, cy - r * 0.25f)
                    close()
                }
                drawPath(leftFang, color = secondary)
                drawPath(rightFang, color = secondary)
            }

            Faction.IRON_DOGS -> {
                // Heavy chamfered square frame
                val cut = r * 0.26f
                val sq = Path().apply {
                    moveTo(cx - r + cut, cy - r)
                    lineTo(cx + r - cut, cy - r)
                    lineTo(cx + r, cy - r + cut)
                    lineTo(cx + r, cy + r - cut)
                    lineTo(cx + r - cut, cy + r)
                    lineTo(cx - r + cut, cy + r)
                    lineTo(cx - r, cy + r - cut)
                    lineTo(cx - r, cy - r + cut)
                    close()
                }
                drawPath(sq, color = MidnightObsidian)
                drawPath(sq, color = rimColor, style = Stroke(width = if (isBoss) 3.4f else 2.6f))
                // Gear-tooth emblem
                drawCircle(color = primary, radius = r * 0.34f, center = Offset(cx, cy), style = Stroke(width = 2.4f))
                for (i in 0 until 6) {
                    val angle = Math.toRadians((60 * i).toDouble())
                    val sx = cx + r * 0.36f * cos(angle).toFloat()
                    val sy = cy + r * 0.36f * sin(angle).toFloat()
                    val ex = cx + r * 0.56f * cos(angle).toFloat()
                    val ey = cy + r * 0.56f * sin(angle).toFloat()
                    drawLine(color = primary, start = Offset(sx, sy), end = Offset(ex, ey), strokeWidth = 2.8f, cap = StrokeCap.Round)
                }
                drawCircle(color = secondary, radius = r * 0.13f, center = Offset(cx, cy))
            }

            Faction.GHOST_CARTEL -> {
                // Diamond frame
                val diamond = Path().apply {
                    moveTo(cx, cy - r)
                    lineTo(cx + r, cy)
                    lineTo(cx, cy + r)
                    lineTo(cx - r, cy)
                    close()
                }
                drawPath(diamond, color = MidnightObsidian)
                drawPath(diamond, color = rimColor, style = Stroke(width = if (isBoss) 3.2f else 2.2f))
                // Skull-mask silhouette
                drawCircle(color = secondary, radius = r * 0.33f, center = Offset(cx, cy - r * 0.08f))
                drawCircle(color = MidnightObsidian, radius = r * 0.09f, center = Offset(cx - r * 0.12f, cy - r * 0.10f))
                drawCircle(color = MidnightObsidian, radius = r * 0.09f, center = Offset(cx + r * 0.12f, cy - r * 0.10f))
                drawLine(
                    color = primary,
                    start = Offset(cx - r * 0.14f, cy + r * 0.24f),
                    end = Offset(cx + r * 0.14f, cy + r * 0.24f),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun TensionFlameRow(
    tension: Int,
    maxTension: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..maxTension) {
            val active = i <= tension
            val tint = when {
                !active -> HairlineNeonRim
                tension >= maxTension -> BrawlCrimson
                tension >= maxTension - 1 -> DogAmber
                else -> SpicyCoral
            }
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
