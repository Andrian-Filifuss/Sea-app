package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.SeaStrings
import com.example.data.UserPrivate
import com.example.ui.FishingState
import com.example.ui.MainViewModel
import com.example.ui.components.MinimalistAvatar
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AmberPearl
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.EmeraldKelp
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SeaFoam
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun FishingScreen(
    strings: SeaStrings,
    user: UserPrivate,
    fishingState: FishingState,
    viewModel: MainViewModel,
    onOpenChatRoom: (String) -> Unit
) {
    val isMale = user.gender != "FEMALE"
    val infinite = rememberInfiniteTransition(label = "fishing_anim")
    val animPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "fish_phase"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.fishingTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureBlack
                        )
                        Text(
                            text = if (isMale) strings.roleAngler else strings.roleFish,
                            style = MaterialTheme.typography.labelLarge,
                            color = PureBlack
                        )
                    }
                    Surface(
                        color = OceanBlue.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "${user.fishingQuota}/5",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureBlack,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${strings.fishingQuotaLabel} • Reset 00:01 • Berkurang saat bertemu match",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureBlack
                )
            }
        }

        // Animated Ocean Stage (Male casts rod; Female fish dives into ocean!)
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = AbyssNavy),
            modifier = Modifier.fillMaxWidth().height(250.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0A4D8C), Color(0xFF042647), AbyssNavy)
                    )
                )

                // Animated ocean surface wave
                val waveY = h * 0.42f
                val wavePath = Path().apply {
                    moveTo(0f, waveY)
                    var x = 0f
                    while (x <= w) {
                        val y = waveY + sin(x / w * 4f * PI.toFloat() + animPhase) * 10f
                        lineTo(x, y)
                        x += 15f
                    }
                }
                drawPath(wavePath, color = SeaFoam, style = Stroke(width = 5f, cap = StrokeCap.Round))

                val activeProgress = if (fishingState.isFishing) (sin(animPhase) + 1f) / 2f else 0.25f

                if (isMale) {
                    // Angler silhouette + casting rod + fishing line into the water
                    drawCircle(color = PureWhite, radius = 16f, center = Offset(w * 0.18f, h * 0.23f))
                    drawLine(
                        color = PureWhite,
                        start = Offset(w * 0.18f, h * 0.26f),
                        end = Offset(w * 0.18f, h * 0.40f),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round
                    )
                    // Fishing rod
                    val rodTip = Offset(w * 0.48f, h * 0.15f + (if (fishingState.isFishing) sin(animPhase) * 12f else 0f))
                    drawLine(
                        color = AmberPearl,
                        start = Offset(w * 0.22f, h * 0.33f),
                        end = rodTip,
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                    // Fishing line down into water
                    val hookPos = Offset(
                        w * (0.52f + activeProgress * 0.12f),
                        h * (0.55f + (if (fishingState.isFishing) sin(animPhase * 2f) * 18f else 0f))
                    )
                    drawLine(
                        color = SeaFoam,
                        start = rodTip,
                        end = hookPos,
                        strokeWidth = 3f
                    )
                    drawCircle(color = CoralWarning, radius = 9f, center = hookPos)
                } else {
                    // Female: stylized fish diving and swimming gracefully into the ocean water
                    val fx = if (fishingState.isFishing) w * (0.22f + 0.56f * ((animPhase / (2f * PI.toFloat())))) else w * 0.5f
                    val fy = h * 0.62f + sin(animPhase * 2f) * (if (fishingState.isFishing) 26f else 8f)
                    drawOval(
                        color = LagoonCyan,
                        topLeft = Offset(fx - 34f, fy - 18f),
                        size = androidx.compose.ui.geometry.Size(68f, 36f)
                    )
                    val tail = Path().apply {
                        moveTo(fx - 30f, fy)
                        lineTo(fx - 54f, fy - 18f)
                        lineTo(fx - 54f, fy + 18f)
                        close()
                    }
                    drawPath(tail, color = AquaTurquoise)
                    drawCircle(color = AbyssNavy, radius = 4f, center = Offset(fx + 18f, fy - 4f))
                }
            }
        }

        // Match notification card ("Kamu mendapatkan ikan!" / "Kamu memakan umpan!" + Chat button)
        val caught = fishingState.caughtCandidate
        if (caught != null && fishingState.bannerMessage != null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldKelp.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = OceanBlue)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = fishingState.bannerMessage,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureBlack,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalistAvatar(avatarId = caught.profile.avatarId, size = 54.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = caught.profile.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureBlack
                            )
                            Text(
                                text = "${caught.profile.country} • ${caught.profile.bio}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureBlack
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.openFishingChat(caught, onOpenChatRoom) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LagoonCyan,
                            contentColor = PureBlack
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("fishing_open_chat_button")
                    ) {
                        Icon(Icons.Rounded.ChatBubble, null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.chatAction, fontWeight = FontWeight.Bold, color = PureBlack)
                    }
                }
            }
        } else if (fishingState.isFishing) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isMale) "Sedang memancing di lautan..." else "Sedang berenang mencari pemancing...",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Kamu bebas membuka halaman chat atau bermain game lain sambil menunggu umpan tersambar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureBlack,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = { viewModel.cancelFishing() }) {
                        Text(strings.cancelSearch, color = PureBlack)
                    }
                }
            }
        } else {
            if (fishingState.bannerMessage != null) {
                Text(
                    text = fishingState.bannerMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureBlack
                )
            }
            Button(
                onClick = { viewModel.startFishing(user) },
                enabled = user.fishingQuota > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LagoonCyan,
                    contentColor = PureBlack
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_fishing_button")
            ) {
                Icon(Icons.Rounded.Phishing, null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (user.fishingQuota > 0) strings.startFishing else "Kuota Memancing Habis (Reset 00:01)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureBlack
                )
            }
        }
    }
}
