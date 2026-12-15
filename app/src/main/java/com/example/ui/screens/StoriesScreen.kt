package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.LocationHelper
import com.example.core.SeaStrings
import com.example.data.ChatRoom
import com.example.data.Story
import com.example.data.StoryComment
import com.example.data.UserPrivate
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.MinimalistAvatar
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PearlMist
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoriesScreen(
    strings: SeaStrings,
    user: UserPrivate,
    storiesState: UiState<List<Story>>,
    chatRoomsState: UiState<List<ChatRoom>>,
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    var storyText by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf("TEXT") }
    var mediaUri by remember { mutableStateOf("") }
    var activeCommentStory by remember { mutableStateOf<Story?>(null) }

    val photoVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) { }
            val mime = context.contentResolver.getType(uri).orEmpty()
            mediaType = if (mime.startsWith("video")) "VIDEO" else "PHOTO"
            mediaUri = uri.toString()
        }
    }

    val rooms = (chatRoomsState as? UiState.Success)?.data.orEmpty()
    val allStories = (storiesState as? UiState.Success)?.data.orEmpty()

    // Visibility filter:
    // Visible if author is self, OR <= 20 km, OR > 20 chat messages AND author approved profile visibility
    val visibleStories = remember(allStories, rooms, user) {
        allStories.filter { story ->
            if (story.authorId == user.userId) return@filter true
            if (story.authorId in user.blockedUserIds) return@filter false
            val dist = LocationHelper.distanceKm(
                user.latitude,
                user.longitude,
                story.latitude,
                story.longitude
            )
            if (dist <= 20.0) return@filter true
            val sharedRoom = rooms.firstOrNull { story.authorId in it.memberUids && it.blockedBy.isBlank() }
            if (sharedRoom != null && sharedRoom.messageCount > 20) {
                val authorIsUserA = sharedRoom.userId == story.authorId
                if (authorIsUserA) sharedRoom.profileVisibleAToB else sharedRoom.profileVisibleBToA
            } else {
                false
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.storiesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = PureBlack
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = storyText,
                        onValueChange = { storyText = it },
                        placeholder = { Text(strings.createStoryHint) },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("story_text_input")
                    )
                    if (mediaUri.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Lampiran $mediaType dipilih",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureBlack
                            )
                            IconButton(onClick = { mediaType = "TEXT"; mediaUri = "" }) {
                                Icon(Icons.Rounded.Close, "Hapus lampiran")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoVideoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("pick_story_media_button")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.pickMediaBtn)
                        }
                        Button(
                            onClick = {
                                if (storyText.isNotBlank() || mediaUri.isNotBlank()) {
                                    viewModel.createStory(user, storyText, mediaType, mediaUri)
                                    storyText = ""
                                    mediaType = "TEXT"
                                    mediaUri = ""
                                }
                            },
                            enabled = storyText.isNotBlank() || mediaUri.isNotBlank(),
                            modifier = Modifier.weight(1f).testTag("post_story_button")
                        ) {
                            Text(strings.postStoryBtn)
                        }
                    }
                }
            }
        }

        if (visibleStories.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.noStoriesNearby,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureBlack,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        }

        items(visibleStories, key = { it.id }) { story ->
            val liked = user.userId in story.likedBy
            val distKm = LocationHelper.distanceKm(
                user.latitude,
                user.longitude,
                story.latitude,
                story.longitude
            )
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MinimalistAvatar(avatarId = story.authorAvatarId, size = 44.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = story.authorName,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureBlack
                            )
                            Text(
                                text = "${"%.1f".format(distKm)} km",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureBlack
                            )
                        }
                    }
                    if (story.contentText.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(story.contentText, style = MaterialTheme.typography.bodyLarge, color = PureBlack)
                    }
                    if (story.mediaUri.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        if (story.mediaType == "VIDEO") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AbyssNavy),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Rounded.PlayCircle, "Video cerita", tint = PureWhite, modifier = Modifier.size(48.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        color = PearlMist.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "Video Cerita",
                                            color = PureBlack,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            AsyncImage(
                                model = story.mediaUri,
                                contentDescription = "Foto cerita",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(200.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.toggleLikeStory(story) },
                                modifier = Modifier.testTag("like_story_${story.id}")
                            ) {
                                Icon(
                                    imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Suka",
                                    tint = if (liked) CoralWarning else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("${story.likesCount}", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { activeCommentStory = story },
                                modifier = Modifier.testTag("comment_story_${story.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ChatBubbleOutline,
                                    contentDescription = "Komentar"
                                )
                            }
                            Text("${story.commentsCount}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    val targetStory = activeCommentStory
    if (targetStory != null) {
        val commentsState by remember(targetStory.id) {
            viewModel.observeComments(targetStory.id)
        }.collectAsStateWithLifecycle(initialValue = UiState.Loading)
        var commentText by remember { mutableStateOf("") }

        ModalBottomSheet(onDismissRequest = { activeCommentStory = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Komentar (${targetStory.authorName})",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureBlack
                )
                Spacer(Modifier.height(10.dp))

                val comments = (commentsState as? UiState.Success<List<StoryComment>>)?.data.orEmpty()
                if (comments.isEmpty()) {
                    Text(
                        text = "Belum ada komentar. Jadilah yang pertama!",
                        style = MaterialTheme.typography.bodySmall,
                        color = PureBlack,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.height(220.dp)) {
                        items(comments, key = { it.id }) { comment ->
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                MinimalistAvatar(avatarId = comment.authorAvatarId, size = 32.dp)
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            comment.authorName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("Tulis komentar...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                viewModel.addStoryComment(targetStory, user, commentText)
                                commentText = ""
                            }
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Kirim komentar", tint = OceanBlue)
                    }
                }
            }
        }
    }
}
