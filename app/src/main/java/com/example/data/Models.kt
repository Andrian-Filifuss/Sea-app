package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    val ballGameStagesCompletedToday: List<Int> = emptyList(),
    val userId: String = "",
    val email: String = "",
    val authProvider: String = "google",
    val phoneNumber: String = "",
    val phoneVerified: Boolean = false,
    val displayName: String = "",
    val gender: String = "UNSET", // MALE, FEMALE, UNSET
    val preferredGender: String = "OPPOSITE", // OPPOSITE, SAME, ANY
    val avatarId: String = "male_1",
    val bio: String = "",
    val country: String = "Indonesia",
    val interests: List<String> = emptyList(),
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val searchTokens: Int = 10,
    val rewardedAdsWatchedToday: Int = 0,
    val bonusAdsWatchedToday: Int = 0,
    val fishingQuota: Int = 5,
    val ballGameBonusTokensToday: Int = 0,
    val ballGameStagesCleared: Int = 0,
    val lastResetDate: String = "",
    val appLanguage: String = "id",
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    val userId: String = "",
    val displayName: String = "",
    val gender: String = "FEMALE", // MALE, FEMALE
    val preferredGender: String = "OPPOSITE", // OPPOSITE, SAME, ANY
    val avatarId: String = "female_1",
    val bio: String = "",
    val country: String = "Indonesia",
    val interests: List<String> = emptyList(),
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val discoverable: Boolean = true,
    val fishingActive: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MatchCandidate(
    val profile: PublicProfile,
    val isBot: Boolean,
    val distanceKm: Double,
    val sharedInterests: List<String>
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val userId: String = "",
    val memberUids: List<String> = emptyList(),
    val partnerId: String = "",
    val partnerName: String = "",
    val partnerAvatarId: String = "female_1",
    val partnerGender: String = "FEMALE",
    val partnerCountry: String = "Indonesia",
    val partnerBot: Boolean = false,
    val sourceType: String = "MATCH", // MATCH or FISHING
    val gameWon: Boolean = true,
    val gameType: String = "PUZZLE",
    val messageCount: Int = 0,
    val consent10UserA: String = "PENDING", // PENDING, ACCEPTED, REJECTED
    val consent10UserB: String = "PENDING",
    val consent20UserA: String = "PENDING",
    val consent20UserB: String = "PENDING",
    val profileVisibleAToB: Boolean = false,
    val profileVisibleBToA: Boolean = false,
    val blockedBy: String = "",
    val botRepliedOnce: Boolean = false,
    val lastMessage: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val text: String = "",
    val hasSensitiveWarning: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarId: String = "female_1",
    val authorGender: String = "FEMALE",
    val contentText: String = "",
    val mediaType: String = "TEXT", // TEXT, PHOTO, VIDEO
    val mediaUri: String = "",
    val latitude: Double = -6.2088,
    val longitude: Double = 106.8456,
    val likesCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val commentsCount: Int = 0,
    val visibilityScope: String = "NEARBY_20KM",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryComment(
    @DocumentId val id: String = "",
    val storyId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorAvatarId: String = "male_1",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val title: String = "",
    val language: String = "Indonesia",
    val active: Boolean = true,
    val participantUids: List<String> = emptyList(),
    val participantNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "SYSTEM",
    val relatedRoomId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)
