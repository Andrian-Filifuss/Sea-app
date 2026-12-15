package com.example.data

import java.util.TimeZone
import android.content.Context
import com.example.R
import com.example.core.LocationHelper
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class SeaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    /**
     * Cycle resets daily at 00:01 local time.
     * Between 00:00:00 and 00:00:59, the previous day's key remains active.
     */

    fun currentCycleDateKey(): String {
        val timeZone = TimeZone.getTimeZone("Asia/Jakarta")

        val cal = Calendar.getInstance(timeZone)

        if (
            cal.get(Calendar.HOUR_OF_DAY) == 0 &&
            cal.get(Calendar.MINUTE) == 0
        ) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        formatter.timeZone = timeZone

        return formatter.format(cal.time)
    }


    fun observeUserPrivate(uid: String): Flow<UserPrivate?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }


    suspend fun ensureUserInitialized(
        email: String,
        googleDisplayName: String
    ): Result<UserPrivate> {

        val uid = auth.currentUser?.uid
            ?: return Result.failure(
                IllegalStateException("Unauthenticated")
            )

        val docRef = db.collection("users").document(uid)

        return try {
            val cycleKey = currentCycleDateKey()

            val cleanName = googleDisplayName
                .ifBlank { "Sea Explorer" }
                .take(50)

            db.runTransaction { transaction ->

                val snap = transaction.get(docRef)

                if (!snap.exists()) {

                    // Membuat data pengguna baru.
                    val payload = mapOf(
                        "userId" to uid,
                        "email" to email.take(150),
                        "authProvider" to "google",
                        "phoneNumber" to "",
                        "phoneVerified" to false,
                        "displayName" to cleanName,
                        "gender" to "UNSET",
                        "preferredGender" to "OPPOSITE",
                        "avatarId" to "male_1",
                        "bio" to "Halo! Saya baru bergabung di Sea.",
                        "country" to "Indonesia",
                        "interests" to listOf("Musik", "Travel"),
                        "latitude" to -6.2088,
                        "longitude" to 106.8456,

                        // Saldo awal dan jatah harian.
                        "searchTokens" to 10,
                        "fishingQuota" to 5,

                        // Reward game bola harian.
                        "ballGameBonusTokensToday" to 0,
                        "ballGameStagesCompletedToday" to emptyList<Int>(),

                        // Reward iklan harian.
                        "rewardedAdsWatchedToday" to 0,
                        "bonusAdsWatchedToday" to 0,

                        // Progres permanen game bola.
                        "ballGameStagesCleared" to 0,

                        "lastResetDate" to cycleKey,
                        "appLanguage" to "id",
                        "blockedUserIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )

                    transaction.set(docRef, payload)

                } else {

                    val lastResetDate =
                        snap.getString("lastResetDate") ?: ""

                    val isNewDay = lastResetDate != cycleKey

                    val updates = mutableMapOf<String, Any>()

                    if (isNewDay) {

                        // Reset seluruh reward harian.
                        updates["searchTokens"] = 10
                        updates["fishingQuota"] = 5

                        // Reset reward iklan.
                        updates["rewardedAdsWatchedToday"] = 0
                        updates["bonusAdsWatchedToday"] = 0

                        // Reset reward game bola harian.
                        updates["ballGameBonusTokensToday"] = 0
                        updates["ballGameStagesCompletedToday"] =
                            emptyList<Int>()

                        // Tandai siklus hari yang baru.
                        updates["lastResetDate"] = cycleKey

                    } else {

                        // Melengkapi field baru pada dokumen pengguna lama.
                        if (!snap.contains("rewardedAdsWatchedToday")) {
                            updates["rewardedAdsWatchedToday"] = 0
                        }

                        if (!snap.contains("bonusAdsWatchedToday")) {
                            updates["bonusAdsWatchedToday"] = 0
                        }

                        if (!snap.contains("ballGameStagesCompletedToday")) {
                            updates["ballGameStagesCompletedToday"] =
                                emptyList<Int>()
                        }
                    }

                    // Simpan perubahan hanya jika memang ada.
                    if (updates.isNotEmpty()) {
                        updates["updatedAt"] =
                            FieldValue.serverTimestamp()

                        transaction.update(docRef, updates)
                    }
                }

                true

            }.await()

            // Ambil data terbaru setelah transaksi selesai.
            val finalSnap = docRef.get().await()

            val user = finalSnap.toObject(
                UserPrivate::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserPrivate(
                userId = uid,
                email = email,
                displayName = cleanName,
                lastResetDate = cycleKey
            )

            Result.success(user)

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                OperationType.WRITE,
                docRef.path
            )
            Result.failure(e)
        }
    }



    suspend fun checkDailyResetIfNeeded(
        user: UserPrivate
    ): Result<Unit> {

        var path = "users/${user.userId}"

        return try {
            val uid = requireUserId()
            path = "users/$uid"

            val docRef = db.collection("users").document(uid)
            val cycleKey = currentCycleDateKey()

            db.runTransaction { transaction ->

                // Selalu baca data terbaru dari Firestore.
                val snapshot = transaction.get(docRef)

                if (!snapshot.exists()) {
                    throw IllegalStateException(
                        "Data pengguna tidak ditemukan."
                    )
                }

                val lastResetDate =
                    snapshot.getString("lastResetDate") ?: ""

                // Reset hanya jika siklus hari sudah berubah.
                if (lastResetDate != cycleKey) {

                    transaction.update(
                        docRef,
                        mapOf(
                            // Reset saldo dan jatah harian.
                            "searchTokens" to 10,
                            "fishingQuota" to 5,

                            // Reset reward iklan.
                            "rewardedAdsWatchedToday" to 0,
                            "bonusAdsWatchedToday" to 0,

                            // Reset reward game bola harian.
                            "ballGameBonusTokensToday" to 0,
                            "ballGameStagesCompletedToday" to emptyList<Int>(),

                            // Simpan tanggal siklus terbaru.
                            "lastResetDate" to cycleKey,

                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                Unit

            }.await()

            Result.success(Unit)

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                OperationType.UPDATE,
                path
            )
            Result.failure(e)
        }
    }


    suspend fun verifyPhoneNumber(phoneNumber: String): Result<Unit> {
        val cleaned = phoneNumber.trim()
        if (cleaned.length < 8 || cleaned.length > 30) {
            return Result.failure(IllegalArgumentException("Nomor telepon tidak valid"))
        }
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "phoneNumber" to cleaned,
                    "phoneVerified" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        gender: String,
        preferredGender: String,
        avatarId: String,
        bio: String,
        country: String,
        interests: List<String>,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        val cleanName = displayName.trim().take(50).ifBlank { "Sea Explorer" }
        val cleanBio = bio.trim().take(200)
        val cleanCountry = country.trim().take(60).ifBlank { "Indonesia" }
        val cleanInterests = interests.take(10)
        val validGender = if (gender == "FEMALE") "FEMALE" else "MALE"
        val validPref = if (preferredGender in listOf("OPPOSITE", "SAME", "ANY")) preferredGender else "OPPOSITE"

        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "gender" to validGender,
                    "preferredGender" to validPref,
                    "avatarId" to avatarId.take(40),
                    "bio" to cleanBio,
                    "country" to cleanCountry,
                    "interests" to cleanInterests,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val pubRef = db.collection("public_profiles").document(uid)
            val pubSnap = pubRef.get().await()
            if (!pubSnap.exists()) {
                pubRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "gender" to validGender,
                        "preferredGender" to validPref,
                        "avatarId" to avatarId.take(40),
                        "bio" to cleanBio,
                        "country" to cleanCountry,
                        "interests" to cleanInterests,
                        "latitude" to latitude,
                        "longitude" to longitude,
                        "discoverable" to true,
                        "fishingActive" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                pubRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "gender" to validGender,
                        "preferredGender" to validPref,
                        "avatarId" to avatarId.take(40),
                        "bio" to cleanBio,
                        "country" to cleanCountry,
                        "interests" to cleanInterests,
                        "latitude" to latitude,
                        "longitude" to longitude,
                        "discoverable" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppLanguage(langCode: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "appLanguage" to langCode.take(10),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLocationCoordinates(lat: Double, lon: Double): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "latitude" to lat,
                    "longitude" to lon,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val pubRef = db.collection("public_profiles").document(uid)
            if (pubRef.get().await().exists()) {
                pubRef.update(
                    mapOf(
                        "latitude" to lat,
                        "longitude" to lon,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }



    suspend fun recordRewardedAd(isBonus: Boolean): Result<Int> {
        var docPath = "users/unknown"

        return try {
            val uid = requireUserId()
            docPath = "users/$uid"

            val docRef = db.collection("users").document(uid)
            val cycleKey = currentCycleDateKey()

            val reward = db.runTransaction { transaction ->
                val snapshot = transaction.get(docRef)

                if (!snapshot.exists()) {
                    throw IllegalStateException("Data pengguna tidak ditemukan.")
                }

                val lastResetDate =
                    snapshot.getString("lastResetDate") ?: ""

                val isNewDay = lastResetDate != cycleKey

                // Saldo token diatur menjadi 10 saat hari baru.
                val currentTokens = if (isNewDay) {
                    10
                } else {
                    (snapshot.getLong("searchTokens") ?: 10L).toInt()
                }

                val mainAds = if (isNewDay) {
                    0
                } else {
                    (snapshot.getLong("rewardedAdsWatchedToday") ?: 0L).toInt()
                }

                val bonusAds = if (isNewDay) {
                    0
                } else {
                    (snapshot.getLong("bonusAdsWatchedToday") ?: 0L).toInt()
                }

                var nextMainAds = mainAds
                var nextBonusAds = bonusAds
                var tokensToAdd = 0

                if (!isBonus) {
                    // Maksimal 5 iklan utama.
                    if (mainAds >= 5) {
                        throw IllegalStateException(
                            "Batas 5 iklan utama hari ini sudah tercapai."
                        )
                    }

                    nextMainAds = mainAds + 1
                    tokensToAdd = 1

                } else {
                    // Bonus hanya tersedia setelah 5 iklan utama.
                    if (mainAds < 5) {
                        throw IllegalStateException(
                            "Selesaikan 5 iklan utama terlebih dahulu."
                        )
                    }

                    // Maksimal 3 iklan bonus.
                    if (bonusAds >= 3) {
                        throw IllegalStateException(
                            "Batas 3 iklan bonus hari ini sudah tercapai."
                        )
                    }

                    nextBonusAds = bonusAds + 1

                    // Hanya iklan bonus ketiga memberikan 1 token.
                    if (nextBonusAds == 3) {
                        tokensToAdd = 1
                    }
                }

                // Saldo maksimal 20 token.
                val nextTokens =
                    (currentTokens + tokensToAdd).coerceAtMost(20)

                // Hitung token yang benar-benar berhasil ditambahkan.
                val actualTokensAdded = nextTokens - currentTokens

                transaction.update(
                    docRef,
                    mapOf(
                        "searchTokens" to nextTokens,
                        "rewardedAdsWatchedToday" to nextMainAds,
                        "bonusAdsWatchedToday" to nextBonusAds,
                        "lastResetDate" to cycleKey,

                        "fishingQuota" to if (isNewDay) 5 else
                            (snapshot.getLong("fishingQuota") ?: 5L).toInt(),

                        "ballGameBonusTokensToday" to if (isNewDay) 0 else
                            (snapshot.getLong("ballGameBonusTokensToday") ?: 0L).toInt(),

                        "ballGameStagesCompletedToday" to if (isNewDay) {
                            emptyList<Int>()
                        } else {
                            snapshot.get("ballGameStagesCompletedToday")
                                ?: emptyList<Int>()
                        },

                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                actualTokensAdded
            }.await()

            Result.success(reward)

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }



    suspend fun consumeSearchToken(): Result<Int> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val next = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val current = (snap.getLong("searchTokens") ?: 0L).toInt()
                if (current <= 0) {
                    throw IllegalStateException("Token cari teman habis.")
                }
                val updated = (current - 1).coerceAtLeast(0)
                tx.update(
                    docRef,
                    mapOf(
                        "searchTokens" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            Result.success(next)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun consumeFishingQuota(): Result<Int> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val next = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val current = (snap.getLong("fishingQuota") ?: 0L).toInt()
                if (current <= 0) {
                    throw IllegalStateException("Kuota memancing hari ini habis.")
                }
                val updated = (current - 1).coerceAtLeast(0)
                tx.update(
                    docRef,
                    mapOf(
                        "fishingQuota" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            Result.success(next)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setFishingActive(active: Boolean): Result<Unit> {
        var docPath = "public_profiles/unknown"
        return try {
            val uid = requireUserId()
            docPath = "public_profiles/$uid"
            val ref = db.collection("public_profiles").document(uid)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "fishingActive" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }



    suspend fun recordBallStageCleared(
        user: UserPrivate,
        newClearedCount: Int
    ): Result<Boolean> {

        var docPath = "users/${user.userId}"

        return try {
            val uid = requireUserId()
            docPath = "users/$uid"

            if (newClearedCount !in 1..20) {
                throw IllegalArgumentException(
                    "Nomor stage harus berada antara 1 sampai 20."
                )
            }

            val docRef = db.collection("users").document(uid)
            val cycleKey = currentCycleDateKey()

            val earnedTokenNow = db.runTransaction { transaction ->

                val snapshot = transaction.get(docRef)

                if (!snapshot.exists()) {
                    throw IllegalStateException(
                        "Data pengguna tidak ditemukan."
                    )
                }

                val lastResetDate =
                    snapshot.getString("lastResetDate") ?: ""

                val isNewDay = lastResetDate != cycleKey

                // Ambil daftar stage unik hari ini.
                val currentStages = if (isNewDay) {
                    emptyList()
                } else {
                    (snapshot.get("ballGameStagesCompletedToday") as? List<*>)
                        ?.mapNotNull { (it as? Number)?.toInt() }
                        ?.filter { it in 1..20 }
                        ?.distinct()
                        ?: emptyList()
                }

                // Reward game bola harian.
                val currentBonus = if (isNewDay) {
                    0
                } else {
                    ((snapshot.get("ballGameBonusTokensToday") as? Number)
                        ?.toInt() ?: 0).coerceIn(0, 2)
                }

                // Saldo awal hari baru selalu 10 token.
                val currentTokens = if (isNewDay) {
                    10
                } else {
                    (snapshot.get("searchTokens") as? Number)
                        ?.toInt() ?: 10
                }

                // Progres permanen tidak pernah direset.
                val currentPermanentProgress =
                    (snapshot.get("ballGameStagesCleared") as? Number)
                        ?.toInt() ?: 0

                // Tambahkan stage hanya jika belum pernah diselesaikan.
                val nextStages = if (newClearedCount in currentStages) {
                    currentStages
                } else {
                    (currentStages + newClearedCount)
                        .distinct()
                        .sorted()
                }

                // Target reward:
                // 10 stage unik = 1 token
                // 20 stage unik = 2 token
                val targetReward =
                    (nextStages.size / 10).coerceAtMost(2)

                val tokensToAdd =
                    (targetReward - currentBonus).coerceAtLeast(0)

                val nextBonus =
                    (currentBonus + tokensToAdd).coerceAtMost(2)

                val nextSearchTokens =
                    (currentTokens + tokensToAdd).coerceAtMost(20)

                // Hitung token yang benar-benar masuk ke saldo.
                val actualTokensAdded =
                    nextSearchTokens - currentTokens

                // Pertahankan progres permanen.
                val nextPermanentProgress =
                    maxOf(currentPermanentProgress, newClearedCount)

                val updates = mutableMapOf<String, Any>(
                    "searchTokens" to nextSearchTokens,
                    "ballGameBonusTokensToday" to nextBonus,
                    "ballGameStagesCompletedToday" to nextStages,
                    "ballGameStagesCleared" to nextPermanentProgress,
                    "lastResetDate" to cycleKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )

                if (isNewDay) {

                    // Reset seluruh penghitung reward harian.
                    updates["fishingQuota"] = 5
                    updates["rewardedAdsWatchedToday"] = 0
                    updates["bonusAdsWatchedToday"] = 0

                } else {

                    // Pertahankan jatah fishing pengguna.
                    updates["fishingQuota"] =
                        (snapshot.get("fishingQuota") as? Number)
                            ?.toInt() ?: 5
                }

                transaction.update(docRef, updates)

                // True hanya jika saldo benar-benar bertambah.
                actualTokensAdded > 0

            }.await()

            Result.success(earnedTokenNow)

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }



    suspend fun findRealMatchCandidate(
        user: UserPrivate,
        genderFilter: String,
        scopeFilter: String,
        selectedInterests: List<String>,
        fishingOnly: Boolean = false
    ): Result<MatchCandidate?> {
        val path = "public_profiles"
        return try {
            val uid = requireUserId()
            val query = if (fishingOnly) {
                db.collection(path)
                    .whereEqualTo("discoverable", true)
                    .whereEqualTo("fishingActive", true)
            } else {
                db.collection(path)
                    .whereEqualTo("discoverable", true)
            }
            val snap = query.limit(50).get().await()
            val profiles = snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val blocked = user.blockedUserIds.toSet()

            val targetGender = when (genderFilter) {
                "OPPOSITE" -> if (user.gender == "MALE") "FEMALE" else "MALE"
                "SAME" -> user.gender
                else -> null
            }

            val candidates = profiles
                .filter { it.userId != uid && it.userId !in blocked }
                .filter { targetGender == null || it.gender == targetGender }
                .map { prof ->
                    val dist = LocationHelper.distanceKm(user.latitude, user.longitude, prof.latitude, prof.longitude)
                    val shared = prof.interests.filter { it in selectedInterests || it in user.interests }
                    MatchCandidate(profile = prof, isBot = false, distanceKm = dist, sharedInterests = shared)
                }
                .filter { candidate ->
                    when (scopeFilter) {
                        "NEARBY_20" -> candidate.distanceKm <= 20.0
                        "DOMESTIC" -> candidate.profile.country.equals(user.country, ignoreCase = true)
                        "INTERNATIONAL" -> !candidate.profile.country.equals(user.country, ignoreCase = true)
                        else -> true
                    }
                }
                .sortedWith(
                    compareByDescending<MatchCandidate> { it.sharedInterests.size }
                        .thenBy { it.distanceKm }
                )

            Result.success(candidates.firstOrNull())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeChatRooms(uid: String): Flow<List<ChatRoom>> = flow {
        val path = "chat_rooms"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createOrOpenChatRoom(
        partner: PublicProfile,
        isBot: Boolean,
        sourceType: String,
        gameWon: Boolean,
        gameType: String
    ): Result<String> {
        val path = "chat_rooms"
        return try {
            val uid = requireUserId()
            val roomId = if (isBot) {
                "room_${uid}_${partner.userId}"
            } else {
                val sorted = listOf(uid, partner.userId).sorted()
                "room_${sorted[0]}_${sorted[1]}"
            }
            val docRef = db.collection(path).document(roomId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "memberUids" to listOf(uid, partner.userId),
                    "partnerId" to partner.userId,
                    "partnerName" to partner.displayName.take(50),
                    "partnerAvatarId" to partner.avatarId.take(40),
                    "partnerGender" to (if (partner.gender == "MALE") "MALE" else "FEMALE"),
                    "partnerCountry" to partner.country.take(60),
                    "partnerBot" to isBot,
                    "sourceType" to sourceType,
                    "gameWon" to gameWon,
                    "gameType" to gameType.take(30),
                    "messageCount" to 0,
                    "consent10UserA" to "PENDING",
                    "consent10UserB" to "PENDING",
                    "consent20UserA" to "PENDING",
                    "consent20UserB" to "PENDING",
                    "profileVisibleAToB" to false,
                    "profileVisibleBToA" to false,
                    "blockedBy" to "",
                    "botRepliedOnce" to false,
                    "lastMessage" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(roomId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val path = "chat_rooms/$roomId/messages"
        emitAll(
            db.collection("chat_rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        room: ChatRoom,
        senderName: String,
        text: String,
        hasSensitiveWarning: Boolean
    ): Result<Unit> {
        val cleanText = text.trim().take(1000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Pesan kosong"))
        val path = "chat_rooms/${room.id}/messages"
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("chat_rooms").document(room.id)
            val msgRef = roomRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "roomId" to room.id,
                    "senderId" to uid,
                    "senderName" to senderName.take(50).ifBlank { "Sea User" },
                    "memberUids" to room.memberUids,
                    "text" to cleanText,
                    "hasSensitiveWarning" to hasSensitiveWarning,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            var nextCount = room.messageCount + 1
            var botReplied = room.botRepliedOnce
            var lastMsg = cleanText.take(300)

            // Bot replies ONLY ONCE with "hallo"
            if (room.partnerBot && !room.botRepliedOnce) {
                val botMsgRef = roomRef.collection("messages").document()
                botMsgRef.set(
                    mapOf(
                        "roomId" to room.id,
                        "senderId" to room.partnerId,
                        "senderName" to room.partnerName.take(50),
                        "memberUids" to room.memberUids,
                        "text" to "hallo",
                        "hasSensitiveWarning" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                nextCount += 1
                botReplied = true
                lastMsg = "hallo"
            }

            roomRef.update(
                mapOf(
                    "messageCount" to nextCount,
                    "botRepliedOnce" to botReplied,
                    "lastMessage" to lastMsg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitConsent10(room: ChatRoom, accept: Boolean): Result<Unit> {
        val path = "chat_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val status = if (accept) "ACCEPTED" else "REJECTED"
            val isUserA = room.userId == uid
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isUserA) {
                updates["consent10UserA"] = status
                if (room.partnerBot) updates["consent10UserB"] = status
            } else {
                updates["consent10UserB"] = status
            }
            db.collection("chat_rooms").document(room.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitConsent20(
        room: ChatRoom,
        acceptChat: Boolean,
        allowViewProfile: Boolean
    ): Result<Unit> {
        val path = "chat_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val status = if (acceptChat) "ACCEPTED" else "REJECTED"
            val isUserA = room.userId == uid
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isUserA) {
                updates["consent20UserA"] = status
                updates["profileVisibleAToB"] = allowViewProfile
                if (room.partnerBot) {
                    updates["consent20UserB"] = status
                    updates["profileVisibleBToA"] = allowViewProfile
                }
            } else {
                updates["consent20UserB"] = status
                updates["profileVisibleBToA"] = allowViewProfile
            }
            db.collection("chat_rooms").document(room.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockChatPartner(room: ChatRoom, user: UserPrivate): Result<Unit> {
        val path = "chat_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            db.collection("chat_rooms").document(room.id).update(
                mapOf(
                    "blockedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val updatedBlocked = (user.blockedUserIds + room.partnerId).distinct().take(100)
            db.collection("users").document(uid).update(
                mapOf(
                    "blockedUserIds" to updatedBlocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeStories(uid: String): Flow<List<Story>> = flow {
        val path = "stories"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibilityScope", "NEARBY_20KM")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createStory(
        author: UserPrivate,
        text: String,
        mediaType: String,
        mediaUri: String
    ): Result<Unit> {
        val path = "stories"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(path).document()
            docRef.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to author.displayName.take(50).ifBlank { "Sea User" },
                    "authorAvatarId" to author.avatarId.take(40),
                    "authorGender" to author.gender,
                    "contentText" to text.trim().take(1000),
                    "mediaType" to mediaType,
                    "mediaUri" to mediaUri.take(500),
                    "latitude" to author.latitude,
                    "longitude" to author.longitude,
                    "likesCount" to 0,
                    "likedBy" to emptyList<String>(),
                    "commentsCount" to 0,
                    "visibilityScope" to "NEARBY_20KM",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLikeStory(story: Story): Result<Unit> {
        val path = "stories/${story.id}"
        return try {
            val uid = requireUserId()
            val currentlyLiked = uid in story.likedBy
            val nextLikedBy = if (currentlyLiked) {
                story.likedBy.filterNot { it == uid }
            } else {
                (story.likedBy + uid).distinct().take(200)
            }
            db.collection("stories").document(story.id).update(
                mapOf(
                    "likedBy" to nextLikedBy,
                    "likesCount" to nextLikedBy.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeStoryComments(storyId: String, uid: String): Flow<List<StoryComment>> = flow {
        val path = "stories/$storyId/comments"
        emitAll(
            db.collection("stories").document(storyId).collection("comments")
                .whereEqualTo("storyId", storyId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoryComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addStoryComment(story: Story, author: UserPrivate, text: String): Result<Unit> {
        val clean = text.trim().take(500)
        if (clean.isBlank()) return Result.failure(IllegalArgumentException("Komentar kosong"))
        val path = "stories/${story.id}/comments"
        return try {
            val uid = requireUserId()
            val storyRef = db.collection("stories").document(story.id)
            storyRef.collection("comments").document().set(
                mapOf(
                    "storyId" to story.id,
                    "authorId" to uid,
                    "authorName" to author.displayName.take(50).ifBlank { "Sea User" },
                    "authorAvatarId" to author.avatarId.take(40),
                    "text" to clean,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            storyRef.update(
                mapOf(
                    "commentsCount" to (story.commentsCount + 1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeVoiceRooms(uid: String): Flow<List<VoiceRoom>> = flow {
        val path = "voice_rooms"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createVoiceRoom(host: UserPrivate, title: String, language: String): Result<String> {
        val path = "voice_rooms"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(path).document()
            docRef.set(
                mapOf(
                    "hostId" to uid,
                    "hostName" to host.displayName.take(50).ifBlank { "Host" },
                    "title" to title.trim().take(80).ifBlank { "Obrolan Laut" },
                    "language" to language.take(30).ifBlank { "Indonesia" },
                    "active" to true,
                    "participantUids" to listOf(uid),
                    "participantNames" to listOf(host.displayName.take(50).ifBlank { "Host" }),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinVoiceRoom(room: VoiceRoom, user: UserPrivate): Result<Unit> {
        val path = "voice_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            if (uid in room.participantUids) return Result.success(Unit)
            if (room.participantUids.size >= 5) {
                return Result.failure(IllegalStateException("Room Voice sudah penuh (maks 5 orang)."))
            }
            val nextUids = room.participantUids + uid
            val nextNames = room.participantNames + user.displayName.take(50).ifBlank { "User" }
            db.collection("voice_rooms").document(room.id).update(
                mapOf(
                    "participantUids" to nextUids,
                    "participantNames" to nextNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveVoiceRoom(room: VoiceRoom): Result<Unit> {
        val path = "voice_rooms/${room.id}"
        return try {
            val uid = requireUserId()
            val idx = room.participantUids.indexOf(uid)
            if (idx < 0) return Result.success(Unit)
            val nextUids = room.participantUids.filterIndexed { i, _ -> i != idx }
            val nextNames = room.participantNames.filterIndexed { i, _ -> i != idx }
            if (room.hostId == uid || nextUids.isEmpty()) {
                db.collection("voice_rooms").document(room.id).update(
                    mapOf(
                        "active" to false,
                        "participantUids" to nextUids,
                        "participantNames" to nextNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.collection("voice_rooms").document(room.id).update(
                    mapOf(
                        "participantUids" to nextUids,
                        "participantNames" to nextNames,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<AppNotification>> = flow {
        val path = "notifications"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createNotification(
        title: String,
        body: String,
        type: String,
        relatedRoomId: String = ""
    ): Result<Unit> {
        val path = "notifications"
        return try {
            val uid = requireUserId()
            db.collection(path).document().set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(100),
                    "body" to body.take(250),
                    "type" to type,
                    "relatedRoomId" to relatedRoomId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val path = "notifications/$notifId"
        return try {
            requireUserId()
            db.collection("notifications").document(notifId).update(
                mapOf("read" to true)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
