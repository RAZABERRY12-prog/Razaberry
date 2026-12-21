package com.example.data.connect

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val razaberryId: String = "",
    val displayName: String = "",
    val avatarInitial: String = "R",
    val course: String = "",
    val streakDays: Int = 0,
    val totalXp: Int = 0,
    val currentActivity: String = "",
    val upcomingActivity: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPrivacySettings(
    val visibilityCollege: String = "SHOW",   // "SHOW" | "BUSY" | "HIDE"
    val visibilityStudy: String = "SHOW",
    val visibilityExams: String = "HIDE",
    val visibilityWorkout: String = "SHOW",
    val visibilityWorkoutDetails: String = "SHOW",
    val visibilityPersonal: String = "BUSY",
    val visibilityMeals: String = "BUSY",
    val visibilityFree: String = "SHOW",
    val sharingPaused: Boolean = false,
    val notifyFriendRequests: Boolean = true,
    val notifyFriendAccepted: Boolean = true,
    val notifySharedInvites: Boolean = true,
    val notifySharedChanges: Boolean = true,
    val notifyUpcomingShared: Boolean = true,
    val updatedAt: Timestamp? = null
) {
    fun modeForCategory(category: String): String {
        if (sharingPaused) return "HIDE"
        return when (category) {
            "Exam" -> visibilityExams
            "College", "Commute" -> visibilityCollege
            "Study", "Tech" -> visibilityStudy
            "Workout", "Mobility" -> if (visibilityWorkoutDetails == "HIDE") "BUSY" else visibilityWorkout
            "Meal", "Break" -> visibilityMeals
            "Free" -> visibilityFree
            "Reflection", "Sleep", "Wake", "Hygiene" -> "HIDE" // Never expose sleep/journal/private wellness blocks
            else -> visibilityPersonal
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FriendRequestDoc(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val toUid: String = "",
    val fromName: String = "",
    val fromCode: String = "",
    val toName: String = "",
    val toCode: String = "",
    val status: String = "PENDING", // "PENDING" | "ACCEPTED" | "REJECTED" | "CANCELLED"
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendshipDoc(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberCodes: Map<String, String> = emptyMap(),
    val status: String = "ACTIVE",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun friendUid(myUid: String): String = memberUids.firstOrNull { it != myUid } ?: ""
    fun friendName(myUid: String): String = memberNames[friendUid(myUid)] ?: "Friend"
    fun friendCode(myUid: String): String = memberCodes[friendUid(myUid)] ?: ""
}

data class SharedBlockItem(
    val title: String = "",
    val startMin: Int = 0,
    val endMin: Int = 0,
    val category: String = "Personal",
    val maskedFlag: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "title" to title.take(60).ifBlank { "BUSY" },
        "startMin" to startMin.coerceIn(0, 1439),
        "endMin" to endMin.coerceIn((startMin + 1).coerceAtMost(1440), 1440),
        "category" to category.take(20).ifBlank { "Personal" },
        "maskedFlag" to maskedFlag
    )

    companion object {
        fun fromMap(map: Map<*, *>): SharedBlockItem {
            val start = (map["startMin"] as? Number)?.toInt() ?: 0
            val end = (map["endMin"] as? Number)?.toInt() ?: (start + 30)
            return SharedBlockItem(
                title = (map["title"] as? String) ?: "BUSY",
                startMin = start.coerceIn(0, 1439),
                endMin = end.coerceIn(start + 1, 1440),
                category = (map["category"] as? String) ?: "Personal",
                maskedFlag = (map["maskedFlag"] as? Boolean) ?: false
            )
        }
    }
}

data class SharedScheduleDay(
    val ownerId: String = "",
    val ownerName: String = "",
    val dateIso: String = "",
    val authorizedUids: List<String> = emptyList(),
    val blocks: List<SharedBlockItem> = emptyList(),
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedActivityDoc(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val title: String = "",
    val description: String = "",
    val location: String = "",
    val category: String = "Study",
    val dateIso: String = "",
    val startMin: Int = 1020,
    val endMin: Int = 1080,
    val status: String = "PROPOSED", // "PROPOSED" | "ACCEPTED" | "DECLINED" | "CANCELLED" | "CHANGE_REQUESTED"
    val approvals: Map<String, String> = emptyMap(),
    val lastUpdatedByUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun isMutuallyApproved(): Boolean =
        status == "ACCEPTED" && participantUids.isNotEmpty() &&
            participantUids.all { approvals[it] == "APPROVED" }
}

@Keep
@IgnoreExtraProperties
data class ConnectNotificationDoc(
    @DocumentId val id: String = "",
    val recipientUid: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val type: String = "FRIEND_REQUEST",
    val title: String = "",
    val body: String = "",
    val refId: String = "",
    val readFlag: Boolean = false,
    val createdAt: Timestamp? = null
)

data class CommonFreeWindow(
    val dateIso: String,
    val startMin: Int,
    val endMin: Int
) {
    val durationMins: Int get() = (endMin - startMin).coerceAtLeast(0)
}

/**
 * Computes overlapping free-time windows between 06:00 (360) and 23:00 (1380)
 * where neither user has a busy (non-Free) block.
 */
fun findCommonFreeWindows(
    dateIso: String,
    myBlocks: List<SharedBlockItem>,
    friendBlocks: List<SharedBlockItem>,
    dayStartMin: Int = 360,
    dayEndMin: Int = 1380,
    minGapMins: Int = 30
): List<CommonFreeWindow> {
    val busy = (myBlocks + friendBlocks)
        .filter { !it.category.equals("Free", ignoreCase = true) && it.endMin > dayStartMin && it.startMin < dayEndMin }
        .map { it.startMin.coerceAtLeast(dayStartMin) to it.endMin.coerceAtMost(dayEndMin) }
        .sortedBy { it.first }

    val merged = mutableListOf<Pair<Int, Int>>()
    for (interval in busy) {
        if (merged.isEmpty() || interval.first > merged.last().second) {
            merged.add(interval)
        } else {
            val prev = merged.removeAt(merged.lastIndex)
            merged.add(prev.first to maxOf(prev.second, interval.second))
        }
    }

    val free = mutableListOf<CommonFreeWindow>()
    var cursor = dayStartMin
    for ((bs, be) in merged) {
        if (bs - cursor >= minGapMins) {
            free.add(CommonFreeWindow(dateIso, cursor, bs))
        }
        cursor = maxOf(cursor, be)
    }
    if (dayEndMin - cursor >= minGapMins) {
        free.add(CommonFreeWindow(dateIso, cursor, dayEndMin))
    }
    return free
}
