package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SeaStrings
import com.example.data.UserPrivate
import com.example.ui.MainViewModel
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AmberPearl
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.EmeraldKelp
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PearlMist
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlin.math.hypot

private data class SpikeHazard(
    val normX: Float,
    val normY: Float,
    val radius: Float = 0.055f,
    val moveAmpX: Float = 0f
)

private data class BallStage(
    val number: Int,
    val startX: Float,
    val startY: Float,
    val finishX: Float,
    val finishY: Float,
    val spikes: List<SpikeHazard>
)

private fun buildStage(stage: Int): BallStage {
    val spikes = mutableListOf<SpikeHazard>()
    val count = (3 + stage).coerceAtMost(14)
    for (i in 0 until count) {
        val row = (i % 4)
        val col = (i / 4)
        val x = (0.20f + ((i * 0.17f + stage * 0.09f) % 0.65f)).coerceIn(0.15f, 0.85f)
        val y = (0.22f + row * 0.17f + col * 0.04f).coerceIn(0.18f, 0.80f)
        val moveAmp = if (stage >= 6 && i % 2 == 0) 0.08f else 0f
        spikes.add(SpikeHazard(normX = x, normY = y, radius = 0.05f, moveAmpX = moveAmp))
    }
    return BallStage(
        number = stage,
        startX = 0.12f,
        startY = 0.88f,
        finishX = 0.88f,
        finishY = 0.12f,
        spikes = spikes
    )
}

@Composable
fun BallGameScreen(
    strings: SeaStrings,
    user: UserPrivate,
    viewModel: MainViewModel
) {
    val tokenCapReached = user.ballGameBonusTokensToday >= 2
    var currentStage by remember { mutableIntStateOf((user.ballGameStagesCleared + 1).coerceIn(1, 20)) }
    val stageSpec = remember(currentStage) { buildStage(currentStage) }

    var ballX by remember(currentStage) { mutableFloatStateOf(stageSpec.startX) }
    var ballY by remember(currentStage) { mutableFloatStateOf(stageSpec.startY) }
    var gameStatus by remember(currentStage) { mutableStateOf("PLAYING") } // PLAYING, HIT, WON
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentStage, gameStatus) {
        while (gameStatus == "PLAYING") {
            delay(40L)
            tick += 1
            val timeFactor = kotlin.math.sin(tick * 0.08f)
            val hit = stageSpec.spikes.any { s ->
                val sx = (s.normX + s.moveAmpX * timeFactor).coerceIn(0.08f, 0.92f)
                hypot((ballX - sx).toDouble(), (ballY - s.normY).toDouble()) < (s.radius + 0.038f)
            }
            if (hit) {
                gameStatus = "HIT"
            } else if (hypot((ballX - stageSpec.finishX).toDouble(), (ballY - stageSpec.finishY).toDouble()) < 0.075f) {
                gameStatus = "WON"
                viewModel.recordBallStageCleared(user, currentStage)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.ballGameTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureBlack
                    )
                    Surface(
                        color = OceanBlue.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Token, null, tint = PureBlack, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${user.ballGameBonusTokensToday}/2",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureBlack
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.ballGameSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PureBlack
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${strings.stageLabel} $currentStage / 20 • Tamat: ${user.ballGameStagesCleared}/20",
                    style = MaterialTheme.typography.labelLarge,
                    color = PureBlack
                )
                Text(
                    text = "Progres reward hari ini: ${user.ballGameStagesCompletedToday.size}/20 stage unik",
                    style = MaterialTheme.typography.labelMedium,
                    color = PureBlack
                )
            }
        }

        if (tokenCapReached) {
            Surface(
                color = AmberPearl.copy(alpha = 0.28f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Batas 2 token bonus game hari ini sudah tercapai! Kamu tetap bisa bermain, tetapi token tambahan bisa diklaim kembali besok jam 00:01.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureBlack,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Interactive Ocean Arena Canvas
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = AbyssNavy),
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(currentStage, gameStatus) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()

                                if (gameStatus == "PLAYING") {
                                    ballX = (ballX + dragAmount.x / size.width)
                                        .coerceIn(0.05f, 0.95f)

                                    ballY = (ballY + dragAmount.y / size.height)
                                        .coerceIn(0.05f, 0.95f)
                                }
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF052444), AbyssNavy))
                    )

                    // Finish Portal
                    val fx = stageSpec.finishX * w
                    val fy = stageSpec.finishY * h
                    drawCircle(color = EmeraldKelp.copy(alpha = 0.28f), radius = 42f, center = Offset(fx, fy))
                    drawCircle(color = EmeraldKelp, radius = 24f, center = Offset(fx, fy))

                    // Spikes / Paku-Duri
                    val timeFactor = kotlin.math.sin(tick * 0.08f)
                    stageSpec.spikes.forEach { s ->
                        val sx = (s.normX + s.moveAmpX * timeFactor).coerceIn(0.08f, 0.92f) * w
                        val sy = s.normY * h
                        val r = s.radius * minOf(w, h)
                        val spikePath = Path().apply {
                            moveTo(sx, sy - r)
                            lineTo(sx + r * 0.9f, sy + r * 0.8f)
                            lineTo(sx - r * 0.9f, sy + r * 0.8f)
                            close()
                        }
                        drawPath(spikePath, color = CoralWarning)
                    }

                    // Pearl Ball
                    drawCircle(
                        color = LagoonCyan.copy(alpha = 0.35f),
                        radius = 28f,
                        center = Offset(ballX * w, ballY * h)
                    )
                    drawCircle(
                        color = PureWhite,
                        radius = 18f,
                        center = Offset(ballX * w, ballY * h)
                    )
                }

                if (gameStatus != "PLAYING") {
                    Surface(
                        color = PearlMist.copy(alpha = 0.92f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (gameStatus == "WON") "Stage $currentStage Selesai!" else "Terkena Duri!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureBlack,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(12.dp))
                            if (gameStatus == "WON") {
                                Button(
                                    onClick = {
                                        currentStage = if (currentStage < 20) currentStage + 1 else 1
                                        ballX = 0.12f
                                        ballY = 0.88f
                                        gameStatus = "PLAYING"
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LagoonCyan,
                                        contentColor = PureBlack
                                    ),
                                    modifier = Modifier.testTag("ball_next_stage_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (currentStage < 20) "Lanjut Stage ${currentStage + 1}" else "Main Lagi Stage 1",
                                        color = PureBlack
                                    )
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        ballX = stageSpec.startX
                                        ballY = stageSpec.startY
                                        gameStatus = "PLAYING"
                                    },
                                    modifier = Modifier.testTag("ball_retry_button")
                                ) {
                                    Text("Coba Lagi Stage $currentStage", color = PureBlack)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Responsive D-Pad controls (also supports touch-drag inside arena)
        if (!tokenCapReached) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledIconButton(
                    onClick = { if (gameStatus == "PLAYING") ballX = (ballX - 0.06f).coerceIn(0.05f, 0.95f) },
                    modifier = Modifier.size(52.dp).testTag("ball_left_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Kiri")
                }
                Spacer(Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledIconButton(
                        onClick = { if (gameStatus == "PLAYING") ballY = (ballY - 0.06f).coerceIn(0.05f, 0.95f) },
                        modifier = Modifier.size(52.dp).testTag("ball_up_btn")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, "Atas")
                    }
                    FilledIconButton(
                        onClick = { if (gameStatus == "PLAYING") ballY = (ballY + 0.06f).coerceIn(0.05f, 0.95f) },
                        modifier = Modifier.size(52.dp).testTag("ball_down_btn")
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Bawah")
                    }
                }
                Spacer(Modifier.width(10.dp))
                FilledIconButton(
                    onClick = { if (gameStatus == "PLAYING") ballX = (ballX + 0.06f).coerceIn(0.05f, 0.95f) },
                    modifier = Modifier.size(52.dp).testTag("ball_right_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Kanan")
                }
            }
        }

        // Quick stage selector row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = { if (currentStage > 1) currentStage -= 1 },
                enabled = currentStage > 1
            ) {
                Text("Stage Sebelumnya")
            }
            OutlinedButton(
                onClick = { if (currentStage < 20) currentStage += 1 },
                enabled = currentStage < 20 && currentStage <= user.ballGameStagesCleared + 1
            ) {
                Text("Stage Berikutnya")
            }
        }
    }
}
