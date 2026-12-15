package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.SeaStrings
import com.example.data.MatchCandidate
import com.example.ui.components.MinimalistAvatar
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.EmeraldKelp
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SeaFoam

private enum class StrategyGameType { PUZZLE, MEMORY, CODE }

@Composable
fun StrategyGamesCard(
    strings: SeaStrings,
    candidate: MatchCandidate,
    onWin: (String) -> Unit,
    onFail: () -> Unit
) {
    var selectedGame by remember { mutableStateOf(StrategyGameType.PUZZLE) }
    var outcome by remember { mutableStateOf<String?>(null) } // null, "WON", "LOST"

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MinimalistAvatar(avatarId = candidate.profile.avatarId, size = 56.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = candidate.profile.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureBlack
                    )
                    Text(
                        text = "${candidate.profile.country} • ${"%.1f".format(candidate.distanceKm)} km",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureBlack
                    )
                    if (candidate.sharedInterests.isNotEmpty()) {
                        Text(
                            text = "Minat sama: ${candidate.sharedInterests.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureBlack
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.solveGameFirst,
                style = MaterialTheme.typography.bodySmall,
                color = PureBlack
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.selectGameTitle,
                style = MaterialTheme.typography.titleMedium,
                color = PureBlack
            )
            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = selectedGame == StrategyGameType.PUZZLE,
                    onClick = { if (outcome == null) selectedGame = StrategyGameType.PUZZLE },
                    label = { Text("Puzzle", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Extension, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedGame == StrategyGameType.MEMORY,
                    onClick = { if (outcome == null) selectedGame = StrategyGameType.MEMORY },
                    label = { Text("Memory", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.GridView, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedGame == StrategyGameType.CODE,
                    onClick = { if (outcome == null) selectedGame = StrategyGameType.CODE },
                    label = { Text("Kode", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            when (outcome) {
                "WON" -> {
                    Surface(
                        color = EmeraldKelp.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.LockOpen, null, tint = EmeraldKelp, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Berhasil! Strategi terpecahkan bersama!",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureBlack,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onWin(selectedGame.name) },
                                modifier = Modifier.fillMaxWidth().testTag("open_chat_after_game_button")
                            ) {
                                Text(strings.openChatBtn, color = PureBlack)
                            }
                        }
                    }
                }
                "LOST" -> {
                    Surface(
                        color = CoralWarning.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Game gagal! Percakapan tidak dapat dilanjutkan.",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureBlack,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onFail,
                                modifier = Modifier.fillMaxWidth().testTag("next_friend_after_fail_button")
                            ) {
                                Text(strings.nextFriendBtn, color = PureBlack)
                            }
                        }
                    }
                }
                else -> {
                    when (selectedGame) {
                        StrategyGameType.PUZZLE -> SeaSlidingPuzzleGame(
                            partnerName = candidate.profile.displayName,
                            onWin = { outcome = "WON" },
                            onLose = { outcome = "LOST" }
                        )
                        StrategyGameType.MEMORY -> CoralMemoryGame(
                            partnerName = candidate.profile.displayName,
                            onWin = { outcome = "WON" },
                            onLose = { outcome = "LOST" }
                        )
                        StrategyGameType.CODE -> AbyssCodeGame(
                            partnerName = candidate.profile.displayName,
                            onWin = { outcome = "WON" },
                            onLose = { outcome = "LOST" }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeaSlidingPuzzleGame(
    partnerName: String,
    onWin: () -> Unit,
    onLose: () -> Unit
) {
    // Solvable 3x3 sliding puzzle (only a few moves away from solved so co-op feels fun & strategic!)
    var tiles by remember {
        mutableStateOf(listOf(1, 2, 3, 4, 5, 0, 7, 8, 6))
    }
    var movesLeft by remember { mutableIntStateOf(16) }
    val solved = listOf(1, 2, 3, 4, 5, 6, 7, 8, 0)

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Susun angka 1-8 berurutan bersama $partnerName! Sisa langkah: $movesLeft",
            style = MaterialTheme.typography.bodySmall,
            color = PureBlack,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.width(210.dp)
        ) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..2) {
                        val idx = r * 3 + c
                        val value = tiles[idx]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (value == 0) SeaFoam.copy(alpha = 0.25f)
                                    else LagoonCyan
                                )
                                .clickable(enabled = value != 0) {
                                    val emptyIdx = tiles.indexOf(0)
                                    val er = emptyIdx / 3
                                    val ec = emptyIdx % 3
                                    val adjacent = (kotlin.math.abs(er - r) + kotlin.math.abs(ec - c)) == 1
                                    if (adjacent) {
                                        val next = tiles.toMutableList()
                                        next[emptyIdx] = value
                                        next[idx] = 0
                                        tiles = next
                                        movesLeft -= 1
                                        if (next == solved) {
                                            onWin()
                                        } else if (movesLeft <= 0) {
                                            onLose()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (value != 0) {
                                Text(
                                    text = "$value",
                                    color = PureBlack,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoralMemoryGame(
    partnerName: String,
    onWin: () -> Unit,
    onLose: () -> Unit
) {
    val symbols = remember {
        listOf("🐚", "🐠", "⚓", "🌊", "🦀", "🐳").flatMap { listOf(it, it) }.shuffled()
    }
    val matched = remember { mutableStateListOf<Int>() }
    var firstPick by remember { mutableStateOf<Int?>(null) }
    var secondPick by remember { mutableStateOf<Int?>(null) }
    var triesLeft by remember { mutableIntStateOf(10) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Cocokkan 6 pasang simbol laut bersama $partnerName! Sisa peluang salah: $triesLeft",
            style = MaterialTheme.typography.bodySmall,
            color = PureBlack,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(240.dp)) {
            for (r in 0..2) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0..3) {
                        val idx = r * 4 + c
                        val isOpen = idx in matched || idx == firstPick || idx == secondPick
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (idx in matched) EmeraldKelp.copy(alpha = 0.35f)
                                    else if (isOpen) LagoonCyan
                                    else SeaFoam
                                )
                                .clickable(enabled = idx !in matched && idx != firstPick) {
                                    if (firstPick == null) {
                                        firstPick = idx
                                        secondPick = null
                                    } else if (secondPick == null) {
                                        val prev = firstPick!!
                                        if (symbols[prev] == symbols[idx]) {
                                            matched.add(prev)
                                            matched.add(idx)
                                            firstPick = null
                                            secondPick = null
                                            if (matched.size == symbols.size) {
                                                onWin()
                                            }
                                        } else {
                                            secondPick = idx
                                            triesLeft -= 1
                                            if (triesLeft <= 0) {
                                                onLose()
                                            } else {
                                                firstPick = null
                                                secondPick = null
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isOpen) symbols[idx] else "?",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureBlack
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AbyssCodeGame(
    partnerName: String,
    onWin: () -> Unit,
    onLose: () -> Unit
) {
    val palette = listOf(
        "Biru" to Color(0xFF48CAE4),
        "Cyan" to Color(0xFF90E0EF),
        "Emas" to Color(0xFFFFD166),
        "Koral" to Color(0xFFFF8A8A)
    )
    val secret = remember { List(4) { (0..3).random() } }
    var guess by remember { mutableStateOf(listOf(0, 1, 2, 3)) }
    val history = remember { mutableStateListOf<Pair<List<Int>, Pair<Int, Int>>>() }
    var attemptsLeft by remember { mutableIntStateOf(6) }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Tebak kode 4 mutiara bersama $partnerName! Sisa percobaan: $attemptsLeft",
            style = MaterialTheme.typography.bodySmall,
            color = PureBlack,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            guess.forEachIndexed { pos, colorIdx ->
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(palette[colorIdx].second)
                        .clickable {
                            val next = guess.toMutableList()
                            next[pos] = (colorIdx + 1) % 4
                            guess = next
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = palette[colorIdx].first.take(1),
                        color = PureBlack,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                var exact = 0
                val secretRem = mutableListOf<Int>()
                val guessRem = mutableListOf<Int>()
                for (i in 0..3) {
                    if (guess[i] == secret[i]) exact++
                    else {
                        secretRem.add(secret[i])
                        guessRem.add(guess[i])
                    }
                }
                var misplaced = 0
                for (g in guessRem) {
                    if (secretRem.remove(g)) misplaced++
                }
                history.add(guess to (exact to misplaced))
                attemptsLeft -= 1
                if (exact == 4) {
                    onWin()
                } else if (attemptsLeft <= 0) {
                    onLose()
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = LagoonCyan,
                contentColor = PureBlack
            )
        ) {
            Text("Cek Kode (Ketuk warna untuk ganti)", color = PureBlack)
        }

        Spacer(Modifier.height(8.dp))
        history.takeLast(4).forEachIndexed { idx, (g, score) ->
            Text(
                text = "#${idx + 1}: [${g.joinToString("-") { palette[it].first.take(1) }}] -> Tepat: ${score.first}, Posisi salah: ${score.second}",
                style = MaterialTheme.typography.labelSmall,
                color = PureBlack
            )
        }
    }
}
