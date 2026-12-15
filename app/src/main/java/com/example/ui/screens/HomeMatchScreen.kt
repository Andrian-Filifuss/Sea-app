package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phishing
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.core.LocationHelper
import com.example.core.SeaStrings
import com.example.data.UserPrivate
import com.example.ui.MainViewModel
import com.example.ui.MatchSearchState
import com.example.ui.theme.AquaTurquoise
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.EmeraldKelp
import com.example.ui.theme.LagoonCyan
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.PearlMist
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SeaFoam
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import android.app.Activity
import com.example.RewardedAdManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeMatchScreen(
    strings: SeaStrings,
    user: UserPrivate,
    matchState: MatchSearchState,
    viewModel: MainViewModel,
    onOpenChatRoom: (String) -> Unit
) {
    val context = LocalContext.current

    val activity = context as? Activity

    val rewardedAdManager = remember(context) {
        RewardedAdManager(context)
    }

    var isRewardedAdReady by remember {
        mutableStateOf(false)
    }

    var isShowingRewardedAd by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        rewardedAdManager.loadAd(
            onLoaded = {
                isRewardedAdReady = true
            },
            onFailed = {
                isRewardedAdReady = false
            }
        )
    }

    val showRewardedAd: (Boolean) -> Unit = { isBonus ->
        if (activity == null) {
            viewModel.postSnackbar("Aktivitas aplikasi tidak tersedia.")
        } else if (isRewardedAdReady && !isShowingRewardedAd) {
            isRewardedAdReady = false
            isShowingRewardedAd = true

            rewardedAdManager.showAd(
                activity = activity,
                onRewardEarned = {
                    viewModel.recordRewardedAdCompleted(isBonus)
                },
                onAdDismissed = {
                    isShowingRewardedAd = false
                },
                onAdFailed = { error ->
                    isShowingRewardedAd = false
                    viewModel.postSnackbar("Iklan gagal ditampilkan: $error")
                },
                onAdReady = {
                    isRewardedAdReady = true
                }
            )
        } else if (!isRewardedAdReady) {
            viewModel.postSnackbar("Iklan sedang dimuat. Silakan tunggu.")
        }
    }

    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember { mutableStateOf(LocationHelper.hasLocationPermission(context)) }
    var gpsEnabled by remember { mutableStateOf(LocationHelper.isLocationServiceEnabled(context)) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        gpsEnabled = LocationHelper.isLocationServiceEnabled(context)
        if (hasPermission && gpsEnabled) {
            scope.launch {
                LocationHelper.fetchCurrentLocation(context)?.let { coords ->
                    viewModel.updateLocation(coords.latitude, coords.longitude)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = LocationHelper.hasLocationPermission(context)
                gpsEnabled = LocationHelper.isLocationServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermission, gpsEnabled) {
        if (hasPermission && gpsEnabled) {
            LocationHelper.fetchCurrentLocation(context)?.let { coords ->
                viewModel.updateLocation(coords.latitude, coords.longitude)
            }
        }
    }

    var genderFilter by remember { mutableStateOf(user.preferredGender.ifBlank { "OPPOSITE" }) }
    var scopeFilter by remember { mutableStateOf("ALL") }
    var genderDropdownExpanded by remember { mutableStateOf(false) }
    var scopeDropdownExpanded by remember { mutableStateOf(false) }

    val genderOptions = listOf(
        "OPPOSITE" to strings.genderPrefOpposite,
        "SAME" to strings.genderPrefSame,
        "ANY" to strings.genderPrefAny
    )
    val scopeOptions = listOf(
        "NEARBY_20" to strings.scopeNearby20,
        "DOMESTIC" to strings.scopeDomestic,
        "INTERNATIONAL" to strings.scopeInternational,
        "ALL" to strings.scopeAll
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Ocean Status Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(SeaFoam, LagoonCyan, AquaTurquoise)))
                    .padding(20.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.findFriendsTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureBlack
                            )
                            Text(
                                text = strings.resetAtMidnight,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureBlack
                            )
                        }
                        Surface(
                            color = PureWhite.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Token, null, tint = PureBlack, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${user.searchTokens}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureBlack,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (hasPermission && gpsEnabled) Icons.Rounded.LocationOn else Icons.Rounded.LocationOff,
                            contentDescription = "Status Lokasi",
                            tint = if (hasPermission && gpsEnabled) EmeraldKelp else CoralWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (hasPermission && gpsEnabled) {
                                "Lokasi aktif (${user.country}) • Siap memindai akurat"
                            } else {
                                strings.locationRequiredMsg
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PureBlack
                        )
                    }
                }
            }
        }

        // Location requirement gate card
        if (!hasPermission || !gpsEnabled) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CoralWarning.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.locationRequiredMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureBlack,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!hasPermission) {
                            Button(
                                onClick = {
                                    permLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("grant_location_button")
                            ) {
                                Text(strings.grantLocationBtn, color = PureBlack)
                            }
                        }
                        if (!gpsEnabled) {
                            OutlinedButton(
                                onClick = { LocationHelper.openLocationSettings(context) },
                                modifier = Modifier.testTag("open_location_settings_button")
                            ) {
                                Text(strings.enableLocationBtn, color = PureBlack)
                            }
                        }
                    }
                }
            }
        }

        // Active Match -> Strategy Game Gate
        val activeCandidate = matchState.candidate
        if (activeCandidate != null) {
            StrategyGamesCard(
                strings = strings,
                candidate = activeCandidate,
                onWin = { gameType ->
                    viewModel.winStrategyGameAndOpenChat(activeCandidate, gameType, onOpenChatRoom)
                },
                onFail = {
                    viewModel.failStrategyGame()
                }
            )
        } else if (matchState.isSearching) {
            OceanRadarCard(
                strings = strings,
                onCancel = { viewModel.cancelFriendSearch() }
            )
        } else {
            if (matchState.gameFailedMessage != null) {
                Surface(
                    color = CoralWarning.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = matchState.gameFailedMessage,
                        color = PureBlack,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Dropdown Filters Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.filterTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureBlack
                    )
                    Spacer(Modifier.height(12.dp))

                    // Dropdown 1: Preferensi Teman
                    val selectedGenderLabel = genderOptions.firstOrNull { it.first == genderFilter }?.second
                        ?: strings.genderPrefOpposite
                    ExposedDropdownMenuBox(
                        expanded = genderDropdownExpanded,
                        onExpandedChange = { genderDropdownExpanded = !genderDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedGenderLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Preferensi Teman", color = PureBlack) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderDropdownExpanded)
                            },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("gender_filter_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = genderDropdownExpanded,
                            onDismissRequest = { genderDropdownExpanded = false }
                        ) {
                            genderOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label, color = PureBlack) },
                                    onClick = {
                                        genderFilter = key
                                        genderDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Dropdown 2: Jangkauan Lokasi
                    val selectedScopeLabel = scopeOptions.firstOrNull { it.first == scopeFilter }?.second
                        ?: strings.scopeAll
                    ExposedDropdownMenuBox(
                        expanded = scopeDropdownExpanded,
                        onExpandedChange = { scopeDropdownExpanded = !scopeDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedScopeLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Jangkauan Lokasi", color = PureBlack) },
                            leadingIcon = { Icon(Icons.Rounded.Public, null, tint = PureBlack) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = scopeDropdownExpanded)
                            },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("scope_filter_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = scopeDropdownExpanded,
                            onDismissRequest = { scopeDropdownExpanded = false }
                        ) {
                            scopeOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label, color = PureBlack) },
                                    onClick = {
                                        scopeFilter = key
                                        scopeDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (!hasPermission || !gpsEnabled) {
                                viewModel.postSnackbar(strings.locationRequiredMsg)
                                if (!hasPermission) {
                                    permLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            } else {
                                viewModel.startFriendSearch(user, genderFilter, scopeFilter, user.interests)
                            }
                        },
                        enabled = user.searchTokens > 0 && hasPermission && gpsEnabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LagoonCyan,
                            contentColor = PureBlack
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("find_friend_button")
                    ) {
                        Icon(Icons.Rounded.Explore, null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (user.searchTokens > 0) strings.findFriendBtn
                            else "Token Habis (Reset 00:01)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureBlack
                        )
                    }
                }
            }
        } // tutup blok else (Column utama TIDAK ditutup di sini)

        // Rewarded Ads Card (di dalam Column utama, selalu tampil)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Dapatkan Token Gratis",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureBlack
                )

                Text(
                    text = "Tonton iklan untuk mendapatkan tambahan Token Cari Teman.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureBlack
                )

                Text(
                    text = "Iklan Utama: ${user.rewardedAdsWatchedToday}/5",
                    fontWeight = FontWeight.SemiBold,
                    color = PureBlack
                )

                LinearProgressIndicator(
                    progress = {
                        (user.rewardedAdsWatchedToday / 5f).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = EmeraldKelp
                )

                Button(
                    onClick = { showRewardedAd(false) },
                    enabled = user.rewardedAdsWatchedToday < 5 &&
                            isRewardedAdReady && !isShowingRewardedAd,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tonton Iklan Utama (+1 Token)")
                }

                Text(
                    text = "Iklan Bonus: ${user.bonusAdsWatchedToday}/3",
                    fontWeight = FontWeight.SemiBold,
                    color = PureBlack
                )

                LinearProgressIndicator(
                    progress = {
                        (user.bonusAdsWatchedToday / 3f).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFD99A22)
                )

                Text(
                    text = if (user.rewardedAdsWatchedToday < 5) {
                        "Selesaikan 5 iklan utama untuk membuka iklan bonus."
                    } else {
                        "Token bonus diberikan setelah iklan bonus ketiga."
                    },
                    color = PureBlack,
                    style = MaterialTheme.typography.bodySmall
                )

                Button(
                    onClick = { showRewardedAd(true) },
                    enabled = user.rewardedAdsWatchedToday >= 5 &&
                            user.bonusAdsWatchedToday < 3 &&
                            isRewardedAdReady &&
                            !isShowingRewardedAd,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tonton Iklan Bonus")
                }
            }
        }

        // Banner informasi fitur SEA (ikut ter-scroll di bawah kartu lain)
        FeatureInfoAutoCarousel()
    } // tutup Column utama
} // tutup fungsi HomeMatchScreen

private data class FeatureSlide(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val colors: List<Color>
)

@Composable
private fun FeatureInfoAutoCarousel() {
    val slides = remember {
        listOf(
            FeatureSlide(
                title = "Cari Teman & Game Strategi",
                subtitle = "Temukan teman terdekat atau mancanegara, lalu pecahkan Puzzle, Memory, atau Kode sebelum mengobrol.",
                badge = "Jelajah",
                icon = Icons.Rounded.Explore,
                colors = listOf(PearlMist, SeaFoam, LagoonCyan)
            ),
            FeatureSlide(
                title = "Memancing Teman Samudra",
                subtitle = "Lempar umpan atau berenang mencari pasangan! Tetap bebas buka chat atau game sambil menunggu match.",
                badge = "Memancing",
                icon = Icons.Rounded.Phishing,
                colors = listOf(SeaFoam, LagoonCyan, AquaTurquoise)
            ),
            FeatureSlide(
                title = "Game Bola 20 Stage",
                subtitle = "Hindari paku & duri menuju portal finish. Selesaikan 10 stage unik untuk +1 token dan 20 stage unik untuk +1 token tambahan!",
                badge = "Hadiah Token",
                icon = Icons.Rounded.SportsEsports,
                colors = listOf(Color(0xFFE0F7FA), LagoonCyan, SeaFoam)
            ),
            FeatureSlide(
                title = "Ruang Cerita Terdekat",
                subtitle = "Bagikan status, foto, atau video dalam radius 20 km. Beri suka dan komentar dengan teman sekitar.",
                badge = "Cerita",
                icon = Icons.Rounded.AutoStories,
                colors = listOf(PearlMist, Color(0xFFBDE8F5), SeaFoam)
            ),
            FeatureSlide(
                title = "Chat Terjemahan & Voice Room",
                subtitle = "Ketuk pesan untuk terjemahkan bahasa asing, atau gabung obrolan suara hingga 5 orang per room.",
                badge = "Chat & Voice",
                icon = Icons.Rounded.ChatBubble,
                colors = listOf(Color(0xFFD6F5F5), SeaFoam, AquaTurquoise)
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })

    LaunchedEffect(Unit) {
        while (true) {
            delay(3500L)
            val nextPage = (pagerState.currentPage + 1) % slides.size
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = tween(durationMillis = 650)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feature_info_carousel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Fitur Unggulan Sea",
            style = MaterialTheme.typography.titleSmall,
            color = PureBlack,
            fontWeight = FontWeight.Bold
        )

        // Strictly non-interactive auto-sliding visual showcase (userScrollEnabled = false, no clickable modifier)
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) { page ->
            val slide = slides[page]
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(Brush.linearGradient(slide.colors))
                ) {
                    // Decorative ocean waves & bubbles illustration
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.35f),
                            radius = h * 0.42f,
                            center = Offset(w * 0.90f, h * 0.25f)
                        )
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.22f),
                            radius = h * 0.28f,
                            center = Offset(w * 0.78f, h * 0.78f)
                        )
                        val wave = Path().apply {
                            moveTo(0f, h * 0.82f)
                            quadraticTo(w * 0.28f, h * 0.68f, w * 0.56f, h * 0.82f)
                            quadraticTo(w * 0.80f, h * 0.94f, w, h * 0.76f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(wave, color = PureWhite.copy(alpha = 0.26f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = PureWhite.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = slide.icon,
                                    contentDescription = slide.title,
                                    tint = OceanBlue,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                color = PureWhite.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = slide.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureBlack,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureBlack,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureBlack,
                                maxLines = 3
                            )
                        }
                    }
                }
            }
        }

        // Passive slide indicator dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            slides.indices.forEach { index ->
                val isSelected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(7.dp)
                        .width(if (isSelected) 20.dp else 7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) OceanBlue else OceanBlue.copy(alpha = 0.25f)
                        )
                )
            }
        }
    }
}

@Composable
private fun OceanRadarCard(
    strings: SeaStrings,
    onCancel: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "radar")
    val pulse by infinite.animateFloat(
        initialValue = 0.2f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = AquaTurquoise.copy(alpha = 1f - pulse),
                        radius = (size.minDimension / 2f) * pulse,
                        style = Stroke(width = 6f)
                    )
                    drawCircle(
                        color = OceanBlue.copy(alpha = 0.25f),
                        radius = size.minDimension * 0.28f
                    )
                }
                Icon(Icons.Rounded.Refresh, null, tint = OceanBlue, modifier = Modifier.size(36.dp))
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = strings.searchingRealUsers,
                style = MaterialTheme.typography.titleMedium,
                color = PureBlack,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Token hanya berkurang jika bertemu teman. Kamu dapat membatalkan kapan saja.",
                style = MaterialTheme.typography.bodySmall,
                color = PureBlack,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = AquaTurquoise
            )
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.testTag("cancel_search_button")
            ) {
                Text(strings.cancelSearch, color = PureBlack)
            }
        }
    }
}