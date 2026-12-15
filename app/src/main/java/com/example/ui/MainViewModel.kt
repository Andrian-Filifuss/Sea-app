package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLang
import com.example.core.ContentModeration
import com.example.core.LocationHelper
import com.example.data.AiTranslationService
import com.example.data.AppNotification
import com.example.data.BotDirectory
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.MatchCandidate
import com.example.data.PublicProfile
import com.example.data.SeaRepository
import com.example.data.Story
import com.example.data.StoryComment
import com.example.data.UserPrivate
import com.example.data.VoiceRoom
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MatchSearchState(
    val isSearching: Boolean = false,
    val elapsedSeconds: Int = 0,
    val candidate: MatchCandidate? = null,
    val gameFailedMessage: String? = null
)

data class FishingState(
    val isFishing: Boolean = false,
    val elapsedSeconds: Int = 0,
    val caughtCandidate: MatchCandidate? = null,
    val bannerMessage: String? = null
)

class MainViewModel(
    private val repository: SeaRepository,
    private val translationService: AiTranslationService,
    val currentUserId: String
) : ViewModel() {

    val userState: StateFlow<UiState<UserPrivate?>> = repository.observeUserPrivate(currentUserId)
        .map<UserPrivate?, UiState<UserPrivate?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "observeUserPrivate failed", root)
            emit(UiState.Error(root.message ?: "Gagal memuat profil"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatRoomsState: StateFlow<UiState<List<ChatRoom>>> = repository.observeChatRooms(currentUserId)
        .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Gagal memuat chat"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val storiesState: StateFlow<UiState<List<Story>>> = repository.observeStories(currentUserId)
        .map<List<Story>, UiState<List<Story>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Gagal memuat cerita"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val voiceRoomsState: StateFlow<UiState<List<VoiceRoom>>> = repository.observeVoiceRooms(currentUserId)
        .map<List<VoiceRoom>, UiState<List<VoiceRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).message ?: "Gagal memuat voice room"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(currentUserId)
            .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).message ?: "Gagal memuat notifikasi"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _matchState = MutableStateFlow(MatchSearchState())
    val matchState: StateFlow<MatchSearchState> = _matchState.asStateFlow()

    private val _fishingState = MutableStateFlow(FishingState())
    val fishingState: StateFlow<FishingState> = _fishingState.asStateFlow()

    private val _translations = MutableStateFlow<Map<String, String>>(emptyMap())
    val translations: StateFlow<Map<String, String>> = _translations.asStateFlow()

    private val _translatingIds = MutableStateFlow<Set<String>>(emptySet())
    val translatingIds: StateFlow<Set<String>> = _translatingIds.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var searchJob: Job? = null
    private var fishingJob: Job? = null


    fun ensureInitialized(email: String, displayName: String) {
        viewModelScope.launch {
            repository.ensureUserInitialized(email, displayName)
                .onSuccess { initializedUser ->
                    Log.d(
                        "TOKEN_DEBUG",
                        "User berhasil diinisialisasi: ${initializedUser.userId}, " +
                                "lastResetDate: ${initializedUser.lastResetDate}, " +
                                "searchTokens: ${initializedUser.searchTokens}"
                    )
                }
                .onFailure {
                    Log.e(
                        "TOKEN_DEBUG",
                        "Inisialisasi user gagal: ${it.message}",
                        it
                    )
                    _snackbarMessage.value =
                        it.localizedMessage ?: "Gagal memuat data pengguna."
                }
        }
    }



    private var lastResetAttemptKey: String? = null

    fun checkDailyReset(user: UserPrivate) {
        val key = repository.currentCycleDateKey()

        if (user.lastResetDate == key) return
        if (lastResetAttemptKey == key) return

        lastResetAttemptKey = key

        viewModelScope.launch {
            repository.checkDailyResetIfNeeded(user)
                .onSuccess {
                    Log.d(
                        "TOKEN_DEBUG",
                        "Reset harian berhasil: $key"
                    )
                }
                .onFailure {
                    Log.w(
                        "TOKEN_DEBUG",
                        "Reset harian gagal: ${it.message}"
                    )

                    // Izinkan percobaan ulang jika gagal.
                    if (lastResetAttemptKey == key) {
                        lastResetAttemptKey = null
                    }
                }
        }
    }


    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postSnackbar(msg: String) {
        _snackbarMessage.value = msg
    }

    fun verifyPhone(phone: String) {
        viewModelScope.launch {
            repository.verifyPhoneNumber(phone)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun saveProfile(
        displayName: String,
        gender: String,
        preferredGender: String,
        avatarId: String,
        bio: String,
        country: String,
        interests: List<String>,
        latitude: Double,
        longitude: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                displayName = displayName,
                gender = gender,
                preferredGender = preferredGender,
                avatarId = avatarId,
                bio = bio,
                country = country,
                interests = interests,
                latitude = latitude,
                longitude = longitude
            ).onSuccess {
                _snackbarMessage.value = "Profil disimpan"
                onDone()
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Gagal menyimpan profil"
            }
        }
    }

    fun updateLanguage(lang: AppLang) {
        viewModelScope.launch {
            repository.updateAppLanguage(lang.code)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun updateLocation(lat: Double, lon: Double) {
        viewModelScope.launch {
            repository.updateLocationCoordinates(lat, lon)
        }
    }

    /**
     * Searches real users first. If none match, waits strictly > 2 minutes (125 seconds)
     * before matching one of the 150 female bot profiles.
     */
    fun startFriendSearch(
        user: UserPrivate,
        genderFilter: String,
        scopeFilter: String,
        selectedInterests: List<String>
    ) {
        if (_matchState.value.isSearching) return
        if (user.searchTokens <= 0) {
            _snackbarMessage.value = "Token cari teman habis. Refresh jam 00:01 atau main Game Bola!"
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _matchState.value = MatchSearchState(isSearching = true, elapsedSeconds = 0)
            var elapsed = 0
            while (elapsed < BOT_WAIT_SECONDS) {
                val realResult = repository.findRealMatchCandidate(
                    user = user,
                    genderFilter = genderFilter,
                    scopeFilter = scopeFilter,
                    selectedInterests = selectedInterests,
                    fishingOnly = false
                ).getOrNull()

                if (realResult != null) {
                    repository.consumeSearchToken()
                        .onFailure {
                            _snackbarMessage.value = it.localizedMessage ?: "Token tidak cukup"
                            _matchState.value = MatchSearchState()
                            return@launch
                        }
                    _matchState.value = MatchSearchState(isSearching = false, candidate = realResult)
                    return@launch
                }
                delay(1_000L)
                elapsed += 1
                _matchState.value = _matchState.value.copy(elapsedSeconds = elapsed)
            }

            // Strictly > 2 minutes elapsed without a real match -> match from 150 female bots
            val canMatchFemaleBot = when (genderFilter) {
                "OPPOSITE" -> user.gender == "MALE"
                "SAME" -> user.gender == "FEMALE"
                else -> true
            }
            if (!canMatchFemaleBot) {
                _matchState.value = MatchSearchState(
                    isSearching = false,
                    gameFailedMessage = "Tidak ada teman yang sesuai filter saat ini."
                )
                return@launch
            }

            repository.consumeSearchToken()
                .onFailure {
                    _snackbarMessage.value = it.localizedMessage ?: "Token tidak cukup"
                    _matchState.value = MatchSearchState()
                    return@launch
                }
            val bot = BotDirectory.pickRandomBot(
                preferredInterests = selectedInterests.ifEmpty { user.interests },
                excludeIds = user.blockedUserIds.toSet()
            )
            val dist = LocationHelper.distanceKm(user.latitude, user.longitude, bot.latitude, bot.longitude)
            val shared = bot.interests.filter { it in selectedInterests || it in user.interests }
            _matchState.value = MatchSearchState(
                isSearching = false,
                candidate = MatchCandidate(profile = bot, isBot = true, distanceKm = dist, sharedInterests = shared)
            )
        }
    }

    fun cancelFriendSearch() {
        searchJob?.cancel()
        _matchState.value = MatchSearchState()
    }

    fun failStrategyGame() {
        _matchState.value = MatchSearchState(
            isSearching = false,
            candidate = null,
            gameFailedMessage = "Permainan gagal! Silakan klik Cari Teman Berikutnya."
        )
    }

    fun winStrategyGameAndOpenChat(
        candidate: MatchCandidate,
        gameType: String,
        onRoomReady: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.createOrOpenChatRoom(
                partner = candidate.profile,
                isBot = candidate.isBot,
                sourceType = "MATCH",
                gameWon = true,
                gameType = gameType
            ).onSuccess { roomId ->
                _matchState.value = MatchSearchState()
                onRoomReady(roomId)
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage ?: "Gagal membuka room chat"
            }
        }
    }

    fun startFishing(user: UserPrivate) {
        if (_fishingState.value.isFishing) return
        if (user.fishingQuota <= 0) {
            _snackbarMessage.value = "Batas memancing hari ini (5x) sudah habis. Kembali besok jam 00:01."
            return
        }
        fishingJob?.cancel()
        fishingJob = viewModelScope.launch {
            repository.setFishingActive(true)
            _fishingState.value = FishingState(isFishing = true, elapsedSeconds = 0)

            var elapsed = 0
            try {
                while (elapsed < BOT_WAIT_SECONDS) {
                    val realMatch = repository.findRealMatchCandidate(
                        user = user,
                        genderFilter = "OPPOSITE",
                        scopeFilter = "ALL",
                        selectedInterests = user.interests,
                        fishingOnly = true
                    ).getOrNull()

                    if (realMatch != null) {
                        repository.consumeFishingQuota()
                            .onFailure {
                                _snackbarMessage.value = it.localizedMessage ?: "Kuota habis"
                                _fishingState.value = FishingState()
                                return@launch
                            }
                        val notifTitle = if (user.gender == "MALE") "Kamu mendapatkan ikan!" else "Kamu memakan umpan!"
                        repository.createNotification(
                            title = notifTitle,
                            body = "${realMatch.profile.displayName} siap diajak mengobrol!",
                            type = if (user.gender == "MALE") "FISHING_MALE" else "FISHING_FEMALE"
                        )
                        _fishingState.value = FishingState(
                            isFishing = false,
                            caughtCandidate = realMatch,
                            bannerMessage = notifTitle
                        )
                        return@launch
                    }
                    delay(1_000L)
                    elapsed += 1
                    _fishingState.value = _fishingState.value.copy(elapsedSeconds = elapsed)
                }

                // Strictly > 2 minutes elapsed: female bots are available for male anglers
                if (user.gender == "MALE") {
                    repository.consumeFishingQuota()
                        .onFailure {
                            _snackbarMessage.value = it.localizedMessage ?: "Kuota habis"
                            _fishingState.value = FishingState()
                            return@launch
                        }
                    val bot = BotDirectory.pickRandomBot(user.interests, user.blockedUserIds.toSet())
                    val dist = LocationHelper.distanceKm(user.latitude, user.longitude, bot.latitude, bot.longitude)
                    val candidate = MatchCandidate(bot, isBot = true, distanceKm = dist, sharedInterests = bot.interests)
                    val title = "Kamu mendapatkan ikan!"
                    repository.createNotification(
                        title = title,
                        body = "${bot.displayName} (${bot.country}) tertarik dengan umpanmu!",
                        type = "FISHING_MALE"
                    )
                    _fishingState.value = FishingState(
                        isFishing = false,
                        caughtCandidate = candidate,
                        bannerMessage = title
                    )
                } else {
                    _fishingState.value = FishingState(
                        isFishing = false,
                        bannerMessage = "Belum ada pemancing yang cocok saat ini. Coba lagi sebentar lagi."
                    )
                }
            } finally {
                repository.setFishingActive(false)
            }
        }
    }

    fun cancelFishing() {
        fishingJob?.cancel()
        viewModelScope.launch { repository.setFishingActive(false) }
        _fishingState.value = FishingState()
    }

    fun openFishingChat(candidate: MatchCandidate, onRoomReady: (String) -> Unit) {
        viewModelScope.launch {
            repository.createOrOpenChatRoom(
                partner = candidate.profile,
                isBot = candidate.isBot,
                sourceType = "FISHING",
                gameWon = true,
                gameType = "FISHING"
            ).onSuccess { roomId ->
                _fishingState.value = FishingState()
                onRoomReady(roomId)
            }.onFailure {
                _snackbarMessage.value = it.localizedMessage
            }
        }
    }


    fun recordRewardedAdCompleted(isBonus: Boolean) {
        viewModelScope.launch {
            repository.recordRewardedAd(isBonus)
                .onSuccess { tokensEarned ->
                    if (tokensEarned > 0) {
                        _snackbarMessage.value =
                            "Selamat! +$tokensEarned Token Cari Teman berhasil diperoleh!"
                    } else {
                        _snackbarMessage.value =
                            "Iklan bonus selesai! Selesaikan 1 iklan bonus lagi untuk mendapatkan token."
                    }
                }
                .onFailure { error ->
                    _snackbarMessage.value =
                        error.localizedMessage ?: "Gagal memproses reward iklan."
                }
        }
    }

    fun recordBallStageCleared(user: UserPrivate, newStageCleared: Int) {
        viewModelScope.launch {
            repository.recordBallStageCleared(user, newStageCleared)
                .onSuccess { earned ->
                    if (earned) {
                        _snackbarMessage.value = "Selamat! +1 Token Cari Teman ditambahkan!"
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun observeMessages(roomId: String) =
        repository.observeMessages(roomId, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).message ?: "Gagal memuat pesan"))
            }

    fun sendChatMessage(room: ChatRoom, senderName: String, text: String) {
        val check = ContentModeration.inspectMessage(text)
        viewModelScope.launch {
            repository.sendMessage(room, senderName, text, hasSensitiveWarning = check.flagged)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun submitConsent10(room: ChatRoom, accept: Boolean) {
        viewModelScope.launch {
            repository.submitConsent10(room, accept)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun submitConsent20(room: ChatRoom, acceptChat: Boolean, allowProfile: Boolean) {
        viewModelScope.launch {
            repository.submitConsent20(room, acceptChat, allowProfile)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun blockUserInRoom(room: ChatRoom, user: UserPrivate, onBlocked: () -> Unit) {
        viewModelScope.launch {
            repository.blockChatPartner(room, user)
                .onSuccess {
                    _snackbarMessage.value = "Pengguna berhasil diblokir."
                    onBlocked()
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun translateChatMessage(messageId: String, text: String, targetLang: AppLang) {
        if (messageId in _translatingIds.value) return
        viewModelScope.launch {
            _translatingIds.value = _translatingIds.value + messageId
            translationService.translateMessage(text, targetLang)
                .onSuccess { translated ->
                    _translations.value = _translations.value + (messageId to translated)
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Gagal menerjemahkan pesan"
                }
            _translatingIds.value = _translatingIds.value - messageId
        }
    }

    fun createStory(author: UserPrivate, text: String, mediaType: String, mediaUri: String) {
        viewModelScope.launch {
            repository.createStory(author, text, mediaType, mediaUri)
                .onSuccess { _snackbarMessage.value = "Cerita berhasil diposting!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun toggleLikeStory(story: Story) {
        viewModelScope.launch {
            repository.toggleLikeStory(story)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun observeComments(storyId: String) =
        repository.observeStoryComments(storyId, currentUserId)
            .map<List<StoryComment>, UiState<List<StoryComment>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).message ?: "Gagal memuat komentar"))
            }

    fun addStoryComment(story: Story, author: UserPrivate, text: String) {
        viewModelScope.launch {
            repository.addStoryComment(story, author, text)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun createVoiceRoom(host: UserPrivate, title: String, language: String) {
        viewModelScope.launch {
            repository.createVoiceRoom(host, title, language)
                .onSuccess { _snackbarMessage.value = "Room Voice dibuat!" }
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun joinVoiceRoom(room: VoiceRoom, user: UserPrivate) {
        viewModelScope.launch {
            repository.joinVoiceRoom(room, user)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun leaveVoiceRoom(room: VoiceRoom) {
        viewModelScope.launch {
            repository.leaveVoiceRoom(room)
                .onFailure { _snackbarMessage.value = it.localizedMessage }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    companion object {
        private const val TAG = "MainViewModel"
        // Strictly > 2 minutes (125 seconds) before matching with a bot
        const val BOT_WAIT_SECONDS = 125
    }
}
