package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AppLang
import com.example.core.SeaStringsProvider
import com.example.core.configureAppCheck
import com.example.data.AiTranslationService
import com.example.data.SeaRepository
import com.example.data.UserPrivate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.FishingState
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PhoneVerificationScreen
import com.example.ui.auth.ProfileAvatarSetupScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.components.MinimalistAvatar
import com.example.ui.components.SeaWaveLogo
import com.example.ui.screens.BallGameScreen
import com.example.ui.screens.ChatHubScreen
import com.example.ui.screens.ChatRoomScreen
import com.example.ui.screens.FishingScreen
import com.example.ui.screens.HomeMatchScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.StoriesScreen
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.EmeraldKelp
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SeaFoam
import com.example.ui.theme.SeaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow


import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds

@Composable
fun BannerAd(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val adWidth = configuration.screenWidthDp

    val adView = remember(context, adWidth) {
        AdView(context).apply {
            setAdSize(
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                    context,
                    adWidth
                )
            )

            adUnitId = "ca-app-pub-9289687815748431/7218845467"

            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(adView) {
        onDispose {
            adView.destroy()
        }
    }

    AndroidView(
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdMobIds.BANNER
                loadAd(AdRequest.Builder().build())
            }
        },
        modifier = Modifier.fillMaxWidth()
    )
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // App Check MUST be configured with launch intent before Compose UI or Firebase operations
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        MobileAds.initialize(this) {}

        setContent {
            SeaTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation()
                }
            }
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var autoSignInTried by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null && !autoSignInTried) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInTried = true },
                onUnauthenticated = { autoSignInTried = true },
                scope = scope
            )
        } else {
            autoSignInTried = true
        }
    }

    val user = currentUser
    val defaultStrings = SeaStringsProvider.get(AppLang.ID)

    if (user == null) {
        AuthScreen(
            strings = defaultStrings,
            onAuthSuccess = { /* AuthStateListener updates automatically */ }
        )
    } else {
        key(user.uid) {
            val viewModel: MainViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        MainViewModel(
                            repository = SeaRepository(app),
                            translationService = AiTranslationService(),
                            currentUserId = user.uid
                        )
                    }
                }
            )

            LaunchedEffect(user.uid) {
                viewModel.ensureInitialized(
                    email = user.email.orEmpty(),
                    displayName = user.displayName.orEmpty()
                )
            }

            SeaAuthenticatedRoot(viewModel = viewModel)
        }
    }
}

private data class BottomNavSpec(
    val index: Int,
    val icon: ImageVector,
    val description: String,
    val tag: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeaAuthenticatedRoot(viewModel: MainViewModel) {
    val userState by viewModel.userState.collectAsStateWithLifecycle()
    val chatRoomsState by viewModel.chatRoomsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val voiceRoomsState by viewModel.voiceRoomsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val matchState by viewModel.matchState.collectAsStateWithLifecycle()
    val fishingState by viewModel.fishingState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    when (val state = userState) {
        UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = OceanBlue)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(state.message, color = com.example.ui.theme.PureBlack)
            }
        }
        is UiState.Success -> {
            val user = state.data
            if (user == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OceanBlue)
                }
                return
            }

            LaunchedEffect(user.lastResetDate) {
                viewModel.checkDailyReset(user)
            }

            val appLang = AppLang.fromCode(user.appLanguage)
            val strings = SeaStringsProvider.get(appLang)

            if (!user.phoneVerified) {
                PhoneVerificationScreen(
                    strings = strings,
                    onVerified = { phone -> viewModel.verifyPhone(phone) }
                )
                return
            }

            if (user.gender == "UNSET") {
                ProfileAvatarSetupScreen(
                    strings = strings,
                    user = user,
                    onSave = { name, gender, pref, avatarId, bio, country, interests ->
                        viewModel.saveProfile(
                            displayName = name,
                            gender = gender,
                            preferredGender = pref,
                            avatarId = avatarId,
                            bio = bio,
                            country = country,
                            interests = interests,
                            latitude = user.latitude,
                            longitude = user.longitude
                        )
                    }
                )
                return
            }

            // Main Authenticated Navigation State
            var currentTab by remember { mutableIntStateOf(0) } // 0=Beranda, 1=Memancing, 2=Game Bola, 3=Cerita, 4=Chat
            var openProfileSettings by remember { mutableStateOf(false) }
            var activeChatRoomId by remember { mutableStateOf<String?>(null) }

            val rooms = (chatRoomsState as? UiState.Success)?.data.orEmpty()
            val activeRoom = activeChatRoomId?.let { id -> rooms.firstOrNull { it.id == id } }

            if (openProfileSettings) {
                ProfileSettingsScreen(
                    strings = strings,
                    currentLang = appLang,
                    user = user,
                    viewModel = viewModel,
                    onBack = { openProfileSettings = false }
                )
            } else if (activeRoom != null) {
                ChatRoomScreen(
                    strings = strings,
                    appLang = appLang,
                    room = activeRoom,
                    user = user,
                    fishingState = fishingState,
                    viewModel = viewModel,
                    onOpenFishingTab = {
                        activeChatRoomId = null
                        currentTab = 1
                    },
                    onBack = { activeChatRoomId = null }
                )
            } else {
                val navItems = listOf(
                    BottomNavSpec(0, Icons.Rounded.Explore, "Beranda", "nav_home"),
                    BottomNavSpec(1, Icons.Rounded.Phishing, "Memancing", "nav_fishing"),
                    BottomNavSpec(2, Icons.Rounded.SportsEsports, "Game Bola", "nav_ball_game"),
                    BottomNavSpec(3, Icons.Rounded.AutoStories, "Cerita", "nav_stories"),
                    BottomNavSpec(4, Icons.Rounded.ChatBubble, "Chat", "nav_chat")
                )

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            modifier = Modifier.statusBarsPadding(),
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = SeaFoam,
                                titleContentColor = com.example.ui.theme.PureBlack
                            ),
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SeaWaveLogo(size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(strings.appName, style = MaterialTheme.typography.headlineSmall, color = com.example.ui.theme.PureBlack)
                                }
                            },
                            actions = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                        .clip(CircleShape)
                                        .clickable { openProfileSettings = true }
                                        .padding(4.dp)
                                        .testTag("profile_settings_button")
                                ) {
                                    MinimalistAvatar(avatarId = user.avatarId, size = 38.dp)
                                }
                            }
                        )
                    },

                    bottomBar = {
                        Column {
                            // Banner hanya muncul di halaman Beranda
                            if (currentTab == 0) {
                                BannerAd()
                            }

                            // NavigationBar tetap seperti sebelumnya
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 8.dp
                            ) {
                                navItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentTab == item.index,
                                        onClick = { currentTab = item.index },
                                        icon = {
                                            Icon(
                                                imageVector = item.icon,
                                                contentDescription = item.description,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        },
                                        alwaysShowLabel = false,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = OceanBlue,
                                            indicatorColor = SeaFoam.copy(alpha = 0.45f),
                                            unselectedIconColor =
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                        }
                    }

                ) { innerPadding ->
                    Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        GlobalFishingBanner(
                            fishingState = fishingState,
                            isOnFishingTab = currentTab == 1,
                            onGoToFishing = { currentTab = 1 },
                            onCancelFishing = { viewModel.cancelFishing() }
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (currentTab) {
                            0 -> HomeMatchScreen(
                                strings = strings,
                                user = user,
                                matchState = matchState,
                                viewModel = viewModel,
                                onOpenChatRoom = { roomId ->
                                    activeChatRoomId = roomId
                                    currentTab = 4
                                }
                            )
                            1 -> FishingScreen(
                                strings = strings,
                                user = user,
                                fishingState = fishingState,
                                viewModel = viewModel,
                                onOpenChatRoom = { roomId ->
                                    activeChatRoomId = roomId
                                    currentTab = 4
                                }
                            )
                            2 -> BallGameScreen(
                                strings = strings,
                                user = user,
                                viewModel = viewModel
                            )
                            3 -> StoriesScreen(
                                strings = strings,
                                user = user,
                                storiesState = storiesState,
                                chatRoomsState = chatRoomsState,
                                viewModel = viewModel
                            )
                            4 -> ChatHubScreen(
                                strings = strings,
                                user = user,
                                chatRoomsState = chatRoomsState,
                                voiceRoomsState = voiceRoomsState,
                                notificationsState = notificationsState,
                                viewModel = viewModel,
                                onOpenChatRoom = { roomId -> activeChatRoomId = roomId }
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
fun GlobalFishingBanner(
    fishingState: FishingState,
    isOnFishingTab: Boolean,
    onGoToFishing: () -> Unit,
    onCancelFishing: () -> Unit
) {
    val showSearching = fishingState.isFishing
    val showCaughtOutsideTab = !fishingState.isFishing && fishingState.caughtCandidate != null && !isOnFishingTab
    AnimatedVisibility(visible = showSearching || showCaughtOutsideTab) {
        if (showSearching) {
            Surface(
                color = LagoonCyan,
                tonalElevation = 4.dp,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_fishing_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!isOnFishingTab) onGoToFishing() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phishing,
                        contentDescription = "Memancing",
                        tint = PureBlack,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Sedang mencari match di fitur memancing...",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = PureBlack,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onCancelFishing,
                        modifier = Modifier.testTag("top_cancel_fishing_button")
                    ) {
                        Text("Batalkan", color = PureBlack, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        } else if (showCaughtOutsideTab) {
            Surface(
                color = EmeraldKelp.copy(alpha = 0.28f),
                tonalElevation = 4.dp,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("global_fishing_caught_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "Match ditemukan",
                        tint = PureBlack,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = fishingState.bannerMessage ?: "Match memancing ditemukan!",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = PureBlack,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onGoToFishing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LagoonCyan,
                            contentColor = PureBlack
                        ),
                        modifier = Modifier.testTag("top_open_fishing_match_button")
                    ) {
                        Text("Lihat", color = PureBlack, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
