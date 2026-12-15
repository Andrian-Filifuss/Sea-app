package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.SeaStrings
import com.example.data.AppNotification
import com.example.data.ChatRoom
import com.example.data.UserPrivate
import com.example.data.VoiceRoom
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.MinimalistAvatar
import com.example.ui.theme.AmberPearl
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.EmeraldKelp
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SeaFoam
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatHubScreen(
    strings: SeaStrings,
    user: UserPrivate,
    chatRoomsState: UiState<List<ChatRoom>>,
    voiceRoomsState: UiState<List<VoiceRoom>>,
    notificationsState: UiState<List<AppNotification>>,
    viewModel: MainViewModel,
    onOpenChatRoom: (String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Pesan, 1 = Voice
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showCreateVoiceDialog by remember { mutableStateOf(false) }

    val rooms = (chatRoomsState as? UiState.Success)?.data.orEmpty()
        .filter { it.blockedBy.isBlank() && it.partnerId !in user.blockedUserIds }
    val voiceRooms = (voiceRoomsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }

    val activeJoinedVoiceRoom = voiceRooms.firstOrNull { user.userId in it.participantUids }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Header row: Pesan | Voice switcher + Notification icon right beside it
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                SegmentedButton(
                    selected = selectedSubTab == 0,
                    onClick = { selectedSubTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("chat_subtab_messages")
                ) {
                    Text(strings.messagesTab)
                }
                SegmentedButton(
                    selected = selectedSubTab == 1,
                    onClick = { selectedSubTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("chat_subtab_voice")
                ) {
                    Text(strings.voiceTab)
                }
            }

            IconButton(
                onClick = { showNotificationsSheet = true },
                modifier = Modifier.size(48.dp).testTag("chat_notifications_button")
            ) {
                BadgedBox(
                    badge = {
                        if (unreadCount > 0) {
                            Badge(containerColor = AmberPearl) {
                                Text("$unreadCount", color = PureBlack)
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = strings.notificationsTitle,
                        tint = OceanBlue
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (selectedSubTab == 0) {
            if (rooms.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Belum ada obrolan aktif. Cari teman atau memancing dulu!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureBlack
                    )
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(rooms, key = { it.id }) { room ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChatRoom(room.id) }
                                .testTag("chat_room_card_${room.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MinimalistAvatar(avatarId = room.partnerAvatarId, size = 50.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = room.partnerName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureBlack
                                    )
                                    Text(
                                        text = room.lastMessage.ifBlank { "Ketuk untuk mulai mengobrol..." },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = PureBlack,
                                        maxLines = 1
                                    )
                                }
                                Surface(
                                    color = AquaTurquoise.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${room.messageCount} chat",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureBlack,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Voice Section (Max 5 people per room)
            if (activeJoinedVoiceRoom != null) {
                ActiveVoiceRoomCard(
                    strings = strings,
                    room = activeJoinedVoiceRoom,
                    onLeave = { viewModel.leaveVoiceRoom(activeJoinedVoiceRoom) }
                )
                Spacer(Modifier.height(12.dp))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.voiceMaxNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureBlack
                    )
                    Button(
                        onClick = { showCreateVoiceDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LagoonCyan,
                            contentColor = PureBlack
                        ),
                        modifier = Modifier.testTag("create_voice_room_button")
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.createVoiceRoom, color = PureBlack)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(voiceRooms, key = { it.id }) { room ->
                    val isJoined = user.userId in room.participantUids
                    val isFull = room.participantUids.size >= 5
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, tint = AquaTurquoise, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(room.title, style = MaterialTheme.typography.titleMedium, color = PureBlack)
                                Text(
                                    text = "Host: ${room.hostName} • ${room.language} • ${room.participantUids.size}/5",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureBlack
                                )
                            }
                            if (!isJoined) {
                                Button(
                                    onClick = { viewModel.joinVoiceRoom(room, user) },
                                    enabled = !isFull && activeJoinedVoiceRoom == null,
                                    modifier = Modifier.testTag("join_voice_${room.id}")
                                ) {
                                    Text(if (isFull) "Penuh" else strings.joinVoice)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateVoiceDialog) {
        var title by remember { mutableStateOf("") }
        var language by remember { mutableStateOf("Indonesia / English") }
        AlertDialog(
            onDismissRequest = { showCreateVoiceDialog = false },
            title = { Text(strings.createVoiceRoom) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul Room Voice") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = language,
                        onValueChange = { language = it },
                        label = { Text("Bahasa") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createVoiceRoom(user, title.ifBlank { "Obrolan Ombak" }, language)
                    showCreateVoiceDialog = false
                }) { Text("Buat") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateVoiceDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(onDismissRequest = { showNotificationsSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text(strings.notificationsTitle, style = MaterialTheme.typography.titleLarge, color = PureBlack)
                Spacer(Modifier.height(10.dp))
                if (notifications.isEmpty()) {
                    Text(
                        text = "Belum ada notifikasi baru.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureBlack,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp)) {
                        items(notifications, key = { it.id }) { notif ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.read) MaterialTheme.colorScheme.surface
                                    else AquaTurquoise.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable { viewModel.markNotificationRead(notif.id) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall, color = PureBlack)
                                    Text(notif.body, style = MaterialTheme.typography.bodySmall, color = PureBlack)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveVoiceRoomCard(
    strings: SeaStrings,
    room: VoiceRoom,
    onLeave: () -> Unit
) {
    val context = LocalContext.current
    var micMuted by remember { mutableStateOf(false) }
    var hasMicPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var micLevel by remember { mutableFloatStateOf(0f) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPerm = granted
    }

    LaunchedEffect(hasMicPerm, micMuted) {
        if (!hasMicPerm || micMuted) {
            micLevel = 0f
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 8000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return@withContext
            val recorder = try {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            } catch (_: SecurityException) {
                null
            } catch (_: Exception) {
                null
            } ?: return@withContext

            try {
                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    recorder.startRecording()
                    val buf = ShortArray(minBuf)
                    while (isActive && !micMuted) {
                        val read = recorder.read(buf, 0, buf.size)
                        if (read > 0) {
                            var peak = 0
                            for (i in 0 until read) {
                                val v = abs(buf[i].toInt())
                                if (v > peak) peak = v
                            }
                            micLevel = (peak / 12000f).coerceIn(0f, 1f)
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    recorder.stop()
                } catch (_: Exception) { }
                recorder.release()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { micLevel = 0f }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SeaFoam),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(room.title, style = MaterialTheme.typography.titleLarge, color = PureBlack)
                    Text(
                        text = "${room.participantUids.size}/5 Peserta • ${room.language}",
                        style = MaterialTheme.typography.labelSmall,
                        color = PureBlack
                    )
                }
                Icon(Icons.Rounded.GraphicEq, null, tint = PureBlack, modifier = Modifier.size(28.dp))
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = room.participantNames.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = PureBlack
            )
            Spacer(Modifier.height(10.dp))

            if (hasMicPerm && !micMuted) {
                LinearProgressIndicator(
                    progress = { micLevel },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = EmeraldKelp
                )
                Spacer(Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (!hasMicPerm) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            micMuted = !micMuted
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (micMuted || !hasMicPerm) CoralWarning else EmeraldKelp,
                        contentColor = PureBlack
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(if (micMuted || !hasMicPerm) Icons.Rounded.MicOff else Icons.Rounded.Mic, null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (!hasMicPerm) "Aktifkan Mic" else if (micMuted) "Unmute" else "Mute",
                        color = PureBlack
                    )
                }

                OutlinedButton(
                    onClick = onLeave,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.leaveVoice, color = PureBlack)
                }
            }
        }
    }
}
