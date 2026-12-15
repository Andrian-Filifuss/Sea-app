package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SeaFoam
import kotlin.math.PI
import kotlin.math.sin

data class MinimalistAvatarSpec(
    val id: String,
    val label: String,
    val gender: String,
    val bgTop: Color,
    val bgBottom: Color,
    val accent: Color,
    val styleIndex: Int
)

object AvatarCatalog {
    val maleAvatars = listOf(
        MinimalistAvatarSpec("male_1", "Pelaut", "MALE", Color(0xFF0A4D8C), Color(0xFF00B4D8), Color(0xFFE0FBFC), 0),
        MinimalistAvatarSpec("male_2", "Penyelam", "MALE", Color(0xFF062C52), Color(0xFF0E74B8), Color(0xFF90E0EF), 1),
        MinimalistAvatarSpec("male_3", "Peselancar", "MALE", Color(0xFF0077B6), Color(0xFF48CAE4), Color(0xFFFFFFFF), 2),
        MinimalistAvatarSpec("male_4", "Navigator", "MALE", Color(0xFF03192F), Color(0xFF0A4D8C), Color(0xFF06D6A0), 3),
        MinimalistAvatarSpec("male_5", "Nakhoda", "MALE", Color(0xFF1D4E89), Color(0xFF00B4D8), Color(0xFFFFB703), 4),
        MinimalistAvatarSpec("male_6", "Penjelajah", "MALE", Color(0xFF023E8A), Color(0xFF48CAE4), Color(0xFFCAF0F8), 5)
    )

    val femaleAvatars = listOf(
        MinimalistAvatarSpec("female_1", "Mutiara", "FEMALE", Color(0xFF0096C7), Color(0xFF90E0EF), Color(0xFFFFFFFF), 0),
        MinimalistAvatarSpec("female_2", "Koral", "FEMALE", Color(0xFF0A4D8C), Color(0xFF48CAE4), Color(0xFFFFB703), 1),
        MinimalistAvatarSpec("female_3", "Ombak", "FEMALE", Color(0xFF00B4D8), Color(0xFFCAF0F8), Color(0xFF062C52), 2),
        MinimalistAvatarSpec("female_4", "Bintang", "FEMALE", Color(0xFF0E74B8), Color(0xFF06D6A0), Color(0xFFFFFFFF), 3),
        MinimalistAvatarSpec("female_5", "Laguna", "FEMALE", Color(0xFF0353A4), Color(0xFF48CAE4), Color(0xFFFFD166), 4),
        MinimalistAvatarSpec("female_6", "Putri Laut", "FEMALE", Color(0xFF0077B6), Color(0xFF90E0EF), Color(0xFFE0FBFC), 5)
    )

    fun find(avatarId: String): MinimalistAvatarSpec =
        (maleAvatars + femaleAvatars).firstOrNull { it.id == avatarId } ?: maleAvatars.first()
}

@Composable
fun MinimalistAvatar(
    avatarId: String,
    size: Dp = 48.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val spec = AvatarCatalog.find(avatarId)
    val clickMod = if (onClick != null) {
        modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .size(size)
            .clip(CircleShape)
    }

    Box(
        modifier = clickMod
            .background(Brush.linearGradient(listOf(spec.bgTop, spec.bgBottom)))
            .then(
                if (selected) Modifier.border(3.dp, LagoonCyan, CircleShape)
                else Modifier.border(1.5.dp, PureWhite.copy(alpha = 0.45f), CircleShape)
            )
            .semantics { contentDescription = "${spec.gender} avatar ${spec.label}" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.16f)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val headR = w * 0.22f
            val headCenter = Offset(cx, h * 0.34f)

            if (spec.gender == "FEMALE") {
                // Minimalist wavy hair halo behind head
                drawCircle(
                    color = spec.accent.copy(alpha = 0.28f),
                    radius = headR * 1.48f,
                    center = Offset(cx, h * 0.37f)
                )
                // Head
                drawCircle(color = spec.accent, radius = headR, center = headCenter)
                // Minimalist shoulders + shell curve
                drawArc(
                    color = spec.accent,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.16f, h * 0.56f),
                    size = Size(w * 0.68f, h * 0.62f)
                )
                // Tiny pearl hairpin accent
                if (spec.styleIndex % 2 == 0) {
                    drawCircle(
                        color = LagoonCyan,
                        radius = w * 0.065f,
                        center = Offset(cx + headR * 0.85f, h * 0.24f)
                    )
                } else {
                    drawCircle(
                        color = PureWhite,
                        radius = w * 0.055f,
                        center = Offset(cx - headR * 0.85f, h * 0.24f)
                    )
                }
            } else {
                // Minimalist male cap/crest accent
                drawCircle(color = spec.accent, radius = headR, center = headCenter)
                drawRoundRect(
                    color = spec.accent.copy(alpha = 0.92f),
                    topLeft = Offset(w * 0.18f, h * 0.60f),
                    size = Size(w * 0.64f, h * 0.44f),
                    cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
                )
                if (spec.styleIndex % 2 == 0) {
                    // Minimalist sailor visor line
                    drawLine(
                        color = LagoonCyan,
                        start = Offset(cx - headR * 0.95f, h * 0.20f),
                        end = Offset(cx + headR * 1.05f, h * 0.20f),
                        strokeWidth = w * 0.08f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun SeaWaveLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(OceanBlue, AquaTurquoise)))
            .border(1.5.dp, SeaFoam.copy(alpha = 0.7f), CircleShape)
            .semantics { contentDescription = "Logo ombak Sea" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.18f)) {
            val w = this.size.width
            val h = this.size.height
            val wave1 = Path().apply {
                moveTo(0f, h * 0.62f)
                cubicTo(w * 0.25f, h * 0.18f, w * 0.55f, h * 0.92f, w, h * 0.42f)
            }
            val wave2 = Path().apply {
                moveTo(w * 0.1f, h * 0.82f)
                cubicTo(w * 0.42f, h * 0.46f, w * 0.68f, h * 1.0f, w * 0.96f, h * 0.66f)
            }
            drawPath(
                path = wave1,
                color = PureWhite,
                style = Stroke(width = w * 0.14f, cap = StrokeCap.Round)
            )
            drawPath(
                path = wave2,
                color = SeaFoam,
                style = Stroke(width = w * 0.10f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun AnimatedOceanBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "ocean_wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        AbyssNavy,
                        Color(0xFF06325C),
                        OceanBlue,
                        Color(0xFF0A669E)
                    )
                )
            )
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, h * 0.22f)
                var x = 0f
                while (x <= w) {
                    val y = h * 0.22f + sin(x / w * 2.5f * PI.toFloat() + phase) * 26f
                    lineTo(x, y)
                    x += 20f
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = path, color = AquaTurquoise.copy(alpha = 0.08f))
        }
        content()
    }
}

@Composable
fun AvatarLabeledChip(
    spec: MinimalistAvatarSpec,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        MinimalistAvatar(avatarId = spec.id, size = 56.dp, selected = selected)
        Text(
            text = spec.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = com.example.ui.theme.PureBlack,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
