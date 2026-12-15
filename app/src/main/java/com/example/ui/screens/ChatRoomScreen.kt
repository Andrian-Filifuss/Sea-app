package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.GlobalFishingBanner
import com.example.core.AppLang
import com.example.core.ContentModeration
import com.example.core.SeaStrings
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.UserPrivate
import com.example.ui.FishingState
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.MinimalistAvatar
import com.example.ui.theme.AmberPearl
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SeaFoam

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    strings: SeaStrings,
    appLang: AppLang,
    room: ChatRoom,
    user: UserPrivate,
    fishingState: FishingState,
    viewModel: MainViewModel,
    onOpenFishingTab: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val messagesState by remember(room.id) {
        viewModel.observeMessages(room.id)
    }.collectAsStateWithLifecycle(initialValue = UiState.Loading)

    val translations by viewModel.translations.collectAsStateWithLifecycle()
    val translatingIds by viewModel.translatingIds.collectAsStateWithLifecycle()

    var draftText by remember { mutableStateOf("") }
    var selectedMsgForTranslate by remember { mutableStateOf<String?>(null) }
    var pendingSensitiveText by remember { mutableStateOf<String?>(null) }
    var pendingSensitiveReasons by remember { mutableStateOf<List<String>>(emptyList()) }
    var showBlockDialog by remember { mutableStateOf(false) }

    val isUserA = room.userId == user.userId
    val myConsent10 = if (isUserA) room.consent10UserA else room.consent10UserB
    val myConsent20 = if (isUserA) room.consent20UserA else room.consent20UserB

    val gatedAt10 = room.messageCount in 10..19 &&
        (room.consent10UserA != "ACCEPTED" || room.consent10UserB != "ACCEPTED")
    val gatedAt20 = room.messageCount in 20..29 &&
        (room.consent20UserA != "ACCEPTED" || room.consent20UserB != "ACCEPTED")
    val rejectedAny = (room.messageCount in 10..19 && (room.consent10UserA == "REJECTED" || room.consent10UserB == "REJECTED")) ||
        (room.messageCount in 20..29 && (room.consent20UserA == "REJECTED" || room.consent20UserB == "REJECTED"))
    val isBlocked = room.blockedBy.isNotBlank()
    val canSend = !gatedAt10 && !gatedAt20 && !rejectedAny && !isBlocked

    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SeaFoam,
                    titleContentColor = PureBlack
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = PureBlack)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalistAvatar(avatarId = room.partnerAvatarId, size = 38.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(room.partnerName, style = MaterialTheme.typography.titleMedium, color = PureBlack)
                            Text(
                                text = "${room.partnerCountry} • ${room.messageCount} chat" +
                                    if (room.messageCount >= 30) " (Bebas Chat)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureBlack
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showBlockDialog = true },
                        modifier = Modifier.testTag("block_user_button")
                    ) {
                        Icon(Icons.Rounded.Block, strings.blockUserBtn, tint = PureBlack)
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (isBlocked) {
                    Surface(
                        color = CoralWarning.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Percakapan ini telah diblokir.",
                            color = PureBlack,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else if (rejectedAny) {
                    Surface(
                        color = CoralWarning.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Salah satu pihak menolak melanjutkan obrolan.",
                            color = PureBlack,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else if (gatedAt10) {
                    Consent10GateCard(
                        strings = strings,
                        partnerName = room.partnerName,
                        myConsent = myConsent10,
                        onRespond = { accept -> viewModel.submitConsent10(room, accept) }
                    )
                } else if (gatedAt20) {
                    Consent20GateCard(
                        strings = strings,
                        partnerName = room.partnerName,
                        myConsent = myConsent20,
                        onRespond = { acceptChat, allowProfile ->
                            viewModel.submitConsent20(room, acceptChat, allowProfile)
                        }
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            placeholder = { Text("Tulis pesan...") },
                            maxLines = 3,
                            modifier = Modifier.weight(1f).testTag("chat_message_input")
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val text = draftText.trim()
                                if (text.isNotBlank() && canSend) {
                                    val mod = ContentModeration.inspectMessage(text)
                                    if (mod.flagged) {
                                        pendingSensitiveText = text
                                        pendingSensitiveReasons = mod.reasons
                                    } else {
                                        viewModel.sendChatMessage(room, user.displayName, text)
                                        draftText = ""
                                    }
                                }
                            },
                            enabled = draftText.isNotBlank() && canSend,
                            modifier = Modifier.size(48.dp).testTag("send_message_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, "Kirim", tint = OceanBlue)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        val messages = (messagesState as? UiState.Success<List<ChatMessage>>)?.data.orEmpty()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            GlobalFishingBanner(
                fishingState = fishingState,
                isOnFishingTab = false,
                onGoToFishing = onOpenFishingTab,
                onCancelFishing = { viewModel.cancelFishing() }
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            item {
                Surface(
                    color = SeaFoam.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ketuk bubble chat untuk memunculkan tombol Terjemahkan. Persetujuan lanjut aktif di chat ke-10 & ke-20, lalu bebas setelah ke-30!",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureBlack,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == user.userId
                val showTranslateChip = selectedMsgForTranslate == msg.id
                val translated = translations[msg.id]
                val isTranslating = msg.id in translatingIds

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    Column(
                        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                        modifier = Modifier.widthIn(max = 290.dp)
                    ) {
                        Surface(
                            color = if (isMine) LagoonCyan else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.clickable {
                                selectedMsgForTranslate = if (showTranslateChip) null else msg.id
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                if (msg.hasSensitiveWarning) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.WarningAmber,
                                            null,
                                            tint = PureBlack,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Peringatan info/etika",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureBlack
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = msg.text,
                                    color = PureBlack,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (translated != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        color = if (isMine) PureWhite.copy(alpha = 0.72f) else AquaTurquoise.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = translated,
                                            color = PureBlack,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // On-click Translate action (never auto-translates!)
                        AnimatedVisibility(visible = showTranslateChip) {
                            TextButton(
                                onClick = {
                                    viewModel.translateChatMessage(msg.id, msg.text, appLang)
                                },
                                modifier = Modifier.testTag("translate_btn_${msg.id}")
                            ) {
                                if (isTranslating) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(6.dp))
                                } else {
                                    Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(strings.translateAction)
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (pendingSensitiveText != null) {
        AlertDialog(
            onDismissRequest = { pendingSensitiveText = null },
            icon = { Icon(Icons.Rounded.WarningAmber, null, tint = AmberPearl) },
            title = { Text(strings.sensitiveWarningTitle) },
            text = {
                Text("${strings.sensitiveWarningBody}\n(${pendingSensitiveReasons.joinToString(", ")})")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toSend = pendingSensitiveText!!
                        pendingSensitiveText = null
                        viewModel.sendChatMessage(room, user.displayName, toSend)
                        draftText = ""
                    },
                    modifier = Modifier.testTag("send_anyway_button")
                ) {
                    Text(strings.sendAnyway)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSensitiveText = null }) {
                    Text(strings.editMessage)
                }
            }
        )
    }

    if (showBlockDialog) {
        AlertDialog(
            onDismissRequest = { showBlockDialog = false },
            title = { Text(strings.blockUserBtn) },
            text = { Text("Blokir ${room.partnerName}? Kalian tidak akan saling terhubung lagi.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralWarning,
                        contentColor = PureBlack
                    ),
                    onClick = {
                        showBlockDialog = false
                        viewModel.blockUserInRoom(room, user, onBack)
                    }
                ) {
                    Text(strings.blockUserBtn, color = PureBlack)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun Consent10GateCard(
    strings: SeaStrings,
    partnerName: String,
    myConsent: String,
    onRespond: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "${strings.consentContinueQuestion} $partnerName?",
                style = MaterialTheme.typography.titleMedium,
                color = PureBlack,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            if (myConsent == "ACCEPTED") {
                Text(
                    text = "Kamu sudah memilih lanjut. Menunggu persetujuan $partnerName...",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureBlack
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onRespond(true) },
                        modifier = Modifier.weight(1f).testTag("consent10_accept")
                    ) { Text(strings.acceptBtn, color = PureBlack) }
                    OutlinedButton(
                        onClick = { onRespond(false) },
                        modifier = Modifier.weight(1f).testTag("consent10_decline")
                    ) { Text(strings.declineBtn, color = PureBlack) }
                }
            }
        }
    }
}

@Composable
private fun Consent20GateCard(
    strings: SeaStrings,
    partnerName: String,
    myConsent: String,
    onRespond: (Boolean, Boolean) -> Unit
) {
    var allowProfile by remember { mutableStateOf(true) }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "${strings.consentContinueQuestion} $partnerName?",
                style = MaterialTheme.typography.titleMedium,
                color = PureBlack,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = allowProfile, onCheckedChange = { allowProfile = it })
                Text(
                    text = "Apakah $partnerName ${strings.consentProfileQuestion}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(6.dp))
            if (myConsent == "ACCEPTED") {
                Text(
                    text = "Menunggu persetujuan $partnerName...",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onRespond(true, allowProfile) },
                        modifier = Modifier.weight(1f).testTag("consent20_accept")
                    ) { Text(strings.acceptBtn) }
                    OutlinedButton(
                        onClick = { onRespond(false, false) },
                        modifier = Modifier.weight(1f).testTag("consent20_decline")
                    ) { Text(strings.declineBtn) }
                }
            }
        }
    }
}
