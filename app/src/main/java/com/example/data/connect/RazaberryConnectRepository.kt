package com.example.data.connect

import android.content.Context
import com.example.R
import com.example.data.local.RoutineBlockEntity
import com.example.data.local.UserProfileEntity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class RazaberryConnectRepository(context: Context) {
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    private fun requireUid(): String =
        FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to use RAZABERRY CONNECT.")

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_-]"), "").take(120)

    private fun sortedFriendshipId(uidA: String, uidB: String): String =
        if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"

    private fun sortedPair(uidA: String, uidB: String): List<String> =
        if (uidA < uidB) listOf(uidA, uidB) else listOf(uidB, uidA)

    // ---- 1. Public Profile (non-PII discovery card) ----
    suspend fun syncPublicProfile(
        profile: UserProfileEntity,
        currentActivity: String,
        upcomingActivity: String
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        val displayName = profile.name.trim().ifBlank { "Razaberry User" }.take(60)
        val rawUsername = displayName.lowercase().replace(Regex("[^a-z0-9_]"), "_").take(24).ifBlank { "user" }
        val username = if (rawUsername.length < 2) "${rawUsername}_r" else rawUsername
        val code = profile.inviteCode.trim().uppercase().take(24).ifBlank { "RAZA-${uid.take(4).uppercase()}" }
        val payload = mapOf(
            "userId" to uid,
            "username" to username,
            "usernameLower" to username.lowercase(),
            "razaberryId" to code,
            "displayName" to displayName,
            "avatarInitial" to displayName.first().uppercaseChar().toString(),
            "course" to profile.collegeCourse.take(80),
            "streakDays" to profile.streakDays.coerceIn(0, 10000),
            "totalXp" to profile.totalXp.coerceIn(0, 10000000),
            "currentActivity" to currentActivity.take(80),
            "upcomingActivity" to upcomingActivity.take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("publicProfiles").document(uid).set(payload).await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.WRITE, "publicProfiles")
    }

    suspend fun searchProfiles(rawQuery: String): Result<List<PublicProfile>> = runCatching {
        val uid = requireUid()
        val q = rawQuery.trim()
        if (q.isEmpty()) return@runCatching emptyList()

        val lower = q.lowercase()
        val upper = q.uppercase()

        val byId = db.collection("publicProfiles")
            .whereEqualTo("razaberryId", upper)
            .limit(10)
            .get()
            .await()
            .documents.mapNotNull { it.toObject(PublicProfile::class.java) }

        val byName = db.collection("publicProfiles")
            .whereGreaterThanOrEqualTo("usernameLower", lower)
            .whereLessThanOrEqualTo("usernameLower", lower + "\uf8ff")
            .limit(15)
            .get()
            .await()
            .documents.mapNotNull { it.toObject(PublicProfile::class.java) }

        (byId + byName)
            .distinctBy { it.userId }
            .filter { it.userId != uid && it.userId.isNotBlank() }
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.LIST, "publicProfiles")
    }

    fun observePublicProfile(targetUid: String): Flow<PublicProfile?> =
        db.collection("publicProfiles").document(targetUid)
            .snapshots()
            .map { it.toObject(PublicProfile::class.java) }
            .catch { err ->
                if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                    handleFirestoreError(err, OperationType.GET, "publicProfiles/$targetUid")
                }
                emit(null)
            }

    // ---- 2. Privacy & Notification Settings (strictly owner-only) ----
    fun observePrivacySettings(): Flow<UserPrivacySettings> {
        val uid = requireUid()
        return db.collection("users").document(uid).collection("private").document("settings")
            .snapshots()
            .map { it.toObject(UserPrivacySettings::class.java) ?: UserPrivacySettings() }
            .catch { err ->
                if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                    handleFirestoreError(err, OperationType.GET, "users/$uid/private/settings")
                }
                emit(UserPrivacySettings())
            }
    }

    suspend fun savePrivacySettings(settings: UserPrivacySettings): Result<Unit> = runCatching {
        val uid = requireUid()
        val payload = mapOf(
            "visibilityCollege" to settings.visibilityCollege,
            "visibilityStudy" to settings.visibilityStudy,
            "visibilityExams" to settings.visibilityExams,
            "visibilityWorkout" to settings.visibilityWorkout,
            "visibilityWorkoutDetails" to settings.visibilityWorkoutDetails,
            "visibilityPersonal" to settings.visibilityPersonal,
            "visibilityMeals" to settings.visibilityMeals,
            "visibilityFree" to settings.visibilityFree,
            "sharingPaused" to settings.sharingPaused,
            "notifyFriendRequests" to settings.notifyFriendRequests,
            "notifyFriendAccepted" to settings.notifyFriendAccepted,
            "notifySharedInvites" to settings.notifySharedInvites,
            "notifySharedChanges" to settings.notifySharedChanges,
            "notifyUpcomingShared" to settings.notifyUpcomingShared,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("private").document("settings")
            .set(payload)
            .await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.WRITE, "users/private/settings")
    }

    suspend fun backupWorkspaceSnapshot(profile: UserProfileEntity): Result<Unit> = runCatching {
        val uid = requireUid()
        db.collection("users").document(uid).collection("workspace").document("profile")
            .set(
                mapOf(
                    "ownerUid" to uid,
                    "name" to profile.name.take(60),
                    "inviteCode" to profile.inviteCode.take(24),
                    "collegeCourse" to profile.collegeCourse.take(80),
                    "wakeUpTime" to profile.wakeUpTime,
                    "bedtime" to profile.bedtime,
                    "collegeStart" to profile.collegeStart,
                    "collegeEnd" to profile.collegeEnd,
                    "workoutStartTime" to profile.workoutStartTime,
                    "workoutDurationMins" to profile.workoutDurationMins,
                    "workoutSplit" to profile.workoutSplit,
                    "totalXp" to profile.totalXp,
                    "streakDays" to profile.streakDays,
                    "accentPreset" to profile.accentPreset,
                    "accentGlowIntensity" to profile.accentGlowIntensity.toDouble(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.WRITE, "users/workspace/profile")
    }

    suspend fun restoreWorkspaceSnapshot(): Result<Map<String, Any>?> = runCatching {
        val uid = requireUid()
        val snap = db.collection("users").document(uid).collection("workspace").document("profile").get().await()
        if (snap.exists()) snap.data else null
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.GET, "users/workspace/profile")
    }

    // ---- 3. Friend Requests & Friendships ----
    fun observeIncomingRequests(): Flow<List<FriendRequestDoc>> {
        val uid = requireUid()
        return db.collection("friendRequests")
            .whereEqualTo("toUid", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(FriendRequestDoc::class.java) }
                    .filter { it.status == "PENDING" }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { err ->
                handleFirestoreError(err, OperationType.LIST, "friendRequests(toUid)")
                throw err
            }
    }

    fun observeOutgoingRequests(): Flow<List<FriendRequestDoc>> {
        val uid = requireUid()
        return db.collection("friendRequests")
            .whereEqualTo("fromUid", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(FriendRequestDoc::class.java) }
                    .filter { it.status == "PENDING" }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { err ->
                handleFirestoreError(err, OperationType.LIST, "friendRequests(fromUid)")
                throw err
            }
    }

    fun observeFriendships(): Flow<List<FriendshipDoc>> {
        val uid = requireUid()
        return db.collection("friendships")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(FriendshipDoc::class.java) }
                    .filter { it.status == "ACTIVE" }
            }
            .catch { err ->
                handleFirestoreError(err, OperationType.LIST, "friendships")
                throw err
            }
    }

    suspend fun sendFriendRequest(
        myName: String,
        myCode: String,
        target: PublicProfile
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        require(target.userId != uid) { "You cannot add yourself." }
        val reqId = "${uid}_${target.userId}"
        val ref = db.collection("friendRequests").document(reqId)
        val existing = ref.get().await()
        if (existing.exists() && existing.getString("status") == "PENDING") {
            throw IllegalStateException("Friend request already pending.")
        }
        if (existing.exists() && existing.getString("status") == "ACCEPTED") {
            throw IllegalStateException("You are already connected with ${target.displayName}.")
        }
        val batch = db.batch()
        if (existing.exists()) {
            batch.update(ref, mapOf("status" to "PENDING", "updatedAt" to FieldValue.serverTimestamp()))
        } else {
            batch.set(
                ref,
                mapOf(
                    "fromUid" to uid,
                    "toUid" to target.userId,
                    "fromName" to myName.take(60).ifBlank { "Friend" },
                    "fromCode" to myCode.take(24).ifBlank { "RAZA-USER" },
                    "toName" to target.displayName.take(60).ifBlank { "Friend" },
                    "toCode" to target.razaberryId.take(24).ifBlank { "RAZA-USER" },
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        val notifRef = db.collection("users").document(target.userId).collection("notifications").document("fr_${sanitizeId(reqId)}_${System.currentTimeMillis()}")
        batch.set(
            notifRef,
            mapOf(
                "recipientUid" to target.userId,
                "actorUid" to uid,
                "actorName" to myName.take(60).ifBlank { "Friend" },
                "type" to "FRIEND_REQUEST",
                "title" to "New Friend Request",
                "body" to "$myName ($myCode) wants to connect schedules on RAZABERRY.",
                "refId" to reqId,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.WRITE, "friendRequests")
    }

    suspend fun acceptFriendRequest(req: FriendRequestDoc): Result<Unit> = runCatching {
        val uid = requireUid()
        require(req.toUid == uid) { "Only the recipient can accept a request." }
        val reqId = req.id.ifBlank { "${req.fromUid}_${req.toUid}" }
        val friendshipId = sortedFriendshipId(req.fromUid, req.toUid)
        val pair = sortedPair(req.fromUid, req.toUid)
        val batch = db.batch()
        batch.update(
            db.collection("friendRequests").document(reqId),
            mapOf("status" to "ACCEPTED", "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.set(
            db.collection("friendships").document(friendshipId),
            mapOf(
                "memberUids" to pair,
                "memberNames" to mapOf(req.fromUid to req.fromName, req.toUid to req.toName),
                "memberCodes" to mapOf(req.fromUid to req.fromCode, req.toUid to req.toCode),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val notifRef = db.collection("users").document(req.fromUid).collection("notifications")
            .document("fa_${sanitizeId(friendshipId)}_${System.currentTimeMillis()}")
        batch.set(
            notifRef,
            mapOf(
                "recipientUid" to req.fromUid,
                "actorUid" to uid,
                "actorName" to req.toName.take(60),
                "type" to "FRIEND_ACCEPTED",
                "title" to "Request Accepted",
                "body" to "${req.toName} accepted your invite! You can now compare schedules.",
                "refId" to friendshipId,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.WRITE, "friendships")
    }

    suspend fun rejectFriendRequest(req: FriendRequestDoc): Result<Unit> = runCatching {
        val reqId = req.id.ifBlank { "${req.fromUid}_${req.toUid}" }
        db.collection("friendRequests").document(reqId)
            .update(mapOf("status" to "REJECTED", "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.UPDATE, "friendRequests")
    }

    suspend fun cancelFriendRequest(req: FriendRequestDoc): Result<Unit> = runCatching {
        val reqId = req.id.ifBlank { "${req.fromUid}_${req.toUid}" }
        db.collection("friendRequests").document(reqId)
            .update(mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.UPDATE, "friendRequests")
    }

    suspend fun removeFriendship(friendship: FriendshipDoc): Result<Unit> = runCatching {
        val uid = requireUid()
        val fId = friendship.id.ifBlank { sortedFriendshipId(friendship.memberUids[0], friendship.memberUids[1]) }
        db.collection("friendships").document(fId).delete().await()
        // Immediately revoke removed friend from our published days so they can no longer read updates
        val friendUid = friendship.friendUid(uid)
        if (friendUid.isNotBlank()) {
            val myDays = db.collection("sharedSchedules").document(uid).collection("days").get().await()
            val batch = db.batch()
            for (doc in myDays.documents) {
                val current = (doc.get("authorizedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                if (friendUid in current) {
                    batch.update(doc.reference, mapOf("authorizedUids" to current.filter { it != friendUid }, "updatedAt" to FieldValue.serverTimestamp()))
                }
            }
            batch.commit().await()
        }
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.DELETE, "friendships")
    }

    // ---- 4. Privacy-Sanitized Shared Schedules ----
    suspend fun publishSharedScheduleDay(
        ownerName: String,
        dateIso: String,
        localBlocks: List<RoutineBlockEntity>,
        privacy: UserPrivacySettings,
        authorizedFriendUids: List<String>
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        val sanitized = localBlocks
            .sortedBy { it.startMin }
            .mapNotNull { block ->
                val mode = privacy.modeForCategory(block.category)
                when (mode) {
                    "HIDE" -> null
                    "BUSY" -> SharedBlockItem(
                        title = "BUSY",
                        startMin = block.startMin,
                        endMin = block.endMin,
                        category = if (block.category == "Free") "Free" else "Busy",
                        maskedFlag = true
                    ).toMap()
                    else -> SharedBlockItem(
                        title = block.title,
                        startMin = block.startMin,
                        endMin = block.endMin,
                        category = block.category,
                        maskedFlag = false
                    ).toMap()
                }
            }
            .take(40)

        val payload = mapOf(
            "ownerId" to uid,
            "ownerName" to ownerName.take(60).ifBlank { "Friend" },
            "dateIso" to dateIso,
            "authorizedUids" to authorizedFriendUids.distinct().take(50),
            "blocks" to sanitized,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("sharedSchedules").document(uid).collection("days").document(dateIso)
            .set(payload)
            .await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.WRITE, "sharedSchedules/days/$dateIso")
    }

    private fun DocumentSnapshot.toSharedScheduleDay(): SharedScheduleDay? {
        if (!exists()) return null
        val ownerId = getString("ownerId") ?: return null
        val ownerName = getString("ownerName") ?: "Friend"
        val dateIso = getString("dateIso") ?: id
        val authorized = (get("authorizedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val rawBlocks = (get("blocks") as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
        return SharedScheduleDay(
            ownerId = ownerId,
            ownerName = ownerName,
            dateIso = dateIso,
            authorizedUids = authorized,
            blocks = rawBlocks.map { SharedBlockItem.fromMap(it) }.sortedBy { it.startMin },
            updatedAt = getTimestamp("updatedAt")
        )
    }

    fun observeFriendSchedules(friendUid: String): Flow<List<SharedScheduleDay>> {
        val uid = requireUid()
        return db.collection("sharedSchedules").document(friendUid).collection("days")
            .whereArrayContains("authorizedUids", uid)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toSharedScheduleDay() } }
            .catch { err ->
                if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                    handleFirestoreError(err, OperationType.LIST, "sharedSchedules/$friendUid/days")
                }
                emit(emptyList())
            }
    }

    // ---- 5. Shared Activities (mutual approval required before syncing to Room) ----
    fun observeSharedActivities(): Flow<List<SharedActivityDoc>> {
        val uid = requireUid()
        return db.collection("sharedActivities")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(SharedActivityDoc::class.java) }
                    .sortedWith(compareBy({ it.dateIso }, { it.startMin }))
            }
            .catch { err ->
                handleFirestoreError(err, OperationType.LIST, "sharedActivities")
                throw err
            }
    }

    suspend fun proposeSharedActivity(
        myName: String,
        friendUid: String,
        friendName: String,
        title: String,
        description: String,
        location: String,
        category: String,
        dateIso: String,
        startMin: Int,
        endMin: Int
    ): Result<String> = runCatching {
        val uid = requireUid()
        require(endMin > startMin) { "End time must be after start time." }
        val activityId = "act_${System.currentTimeMillis()}_${uid.take(6)}"
        val batch = db.batch()
        batch.set(
            db.collection("sharedActivities").document(activityId),
            mapOf(
                "creatorUid" to uid,
                "creatorName" to myName.take(60).ifBlank { "Friend" },
                "participantUids" to listOf(uid, friendUid),
                "participantNames" to mapOf(uid to myName.take(60), friendUid to friendName.take(60)),
                "title" to title.trim().take(80),
                "description" to description.trim().take(300),
                "location" to location.trim().take(100),
                "category" to category.take(24),
                "dateIso" to dateIso,
                "startMin" to startMin.coerceIn(0, 1439),
                "endMin" to endMin.coerceIn(startMin + 1, 1440),
                "status" to "PROPOSED",
                "approvals" to mapOf(uid to "APPROVED", friendUid to "PENDING"),
                "lastUpdatedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("users").document(friendUid).collection("notifications")
                .document("ai_${sanitizeId(activityId)}"),
            mapOf(
                "recipientUid" to friendUid,
                "actorUid" to uid,
                "actorName" to myName.take(60),
                "type" to "ACTIVITY_INVITE",
                "title" to "Shared Activity Invite",
                "body" to "$myName proposed '$title' on $dateIso.",
                "refId" to activityId,
                "readFlag" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        activityId
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.CREATE, "sharedActivities")
    }

    suspend fun respondToSharedActivity(
        activity: SharedActivityDoc,
        myName: String,
        approve: Boolean
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        val updatedApprovals = activity.approvals.toMutableMap().apply {
            put(uid, if (approve) "APPROVED" else "DECLINED")
        }
        val allApproved = activity.participantUids.all { updatedApprovals[it] == "APPROVED" }
        val newStatus = when {
            !approve -> "DECLINED"
            allApproved -> "ACCEPTED"
            else -> "PROPOSED"
        }
        val otherUids = activity.participantUids.filter { it != uid }
        val batch = db.batch()
        batch.update(
            db.collection("sharedActivities").document(activity.id),
            mapOf(
                "approvals" to updatedApprovals,
                "status" to newStatus,
                "lastUpdatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        for (other in otherUids) {
            batch.set(
                db.collection("users").document(other).collection("notifications")
                    .document("ar_${sanitizeId(activity.id)}_${System.currentTimeMillis()}"),
                mapOf(
                    "recipientUid" to other,
                    "actorUid" to uid,
                    "actorName" to myName.take(60),
                    "type" to if (approve) "ACTIVITY_ACCEPTED" else "ACTIVITY_DECLINED",
                    "title" to if (approve) "Activity Approved" else "Activity Declined",
                    "body" to if (approve) "$myName approved '${activity.title}' — synced to both timetables!" else "$myName declined '${activity.title}'.",
                    "refId" to activity.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.UPDATE, "sharedActivities/${activity.id}")
    }

    suspend fun requestChangeOrCancelActivity(
        activity: SharedActivityDoc,
        myName: String,
        cancel: Boolean,
        newStartMin: Int = activity.startMin,
        newEndMin: Int = activity.endMin,
        newDateIso: String = activity.dateIso
    ): Result<Unit> = runCatching {
        val uid = requireUid()
        val otherUids = activity.participantUids.filter { it != uid }
        val newApprovals = if (cancel) activity.approvals else activity.participantUids.associateWith { if (it == uid) "APPROVED" else "PENDING" }
        val batch = db.batch()
        batch.update(
            db.collection("sharedActivities").document(activity.id),
            mapOf(
                "status" to if (cancel) "CANCELLED" else "CHANGE_REQUESTED",
                "dateIso" to newDateIso,
                "startMin" to newStartMin,
                "endMin" to newEndMin,
                "approvals" to newApprovals,
                "lastUpdatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        for (other in otherUids) {
            batch.set(
                db.collection("users").document(other).collection("notifications")
                    .document("ac_${sanitizeId(activity.id)}_${System.currentTimeMillis()}"),
                mapOf(
                    "recipientUid" to other,
                    "actorUid" to uid,
                    "actorName" to myName.take(60),
                    "type" to if (cancel) "ACTIVITY_CANCELLED" else "ACTIVITY_CHANGED",
                    "title" to if (cancel) "Shared Activity Cancelled" else "Change Confirmation Needed",
                    "body" to if (cancel) "$myName cancelled '${activity.title}'." else "$myName proposed a new time for '${activity.title}' on $newDateIso.",
                    "refId" to activity.id,
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.UPDATE, "sharedActivities/${activity.id}")
    }

    // ---- 6. Notifications ----
    fun observeNotifications(): Flow<List<ConnectNotificationDoc>> {
        val uid = requireUid()
        return db.collection("users").document(uid).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(ConnectNotificationDoc::class.java) } }
            .catch { err ->
                if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                    handleFirestoreError(err, OperationType.LIST, "users/$uid/notifications")
                }
                emit(emptyList())
            }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> = runCatching {
        val uid = requireUid()
        db.collection("users").document(uid).collection("notifications").document(notifId)
            .update(mapOf("readFlag" to true))
            .await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.UPDATE, "users/notifications/$notifId")
    }

    suspend fun markAllNotificationsRead(items: List<ConnectNotificationDoc>): Result<Unit> = runCatching {
        val uid = requireUid()
        val unread = items.filter { !it.readFlag && it.id.isNotBlank() }
        if (unread.isEmpty()) return@runCatching
        val batch = db.batch()
        unread.forEach { n ->
            batch.update(
                db.collection("users").document(uid).collection("notifications").document(n.id),
                mapOf("readFlag" to true)
            )
        }
        batch.commit().await()
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.UPDATE, "users/notifications")
    }

    suspend fun deleteNotification(notifId: String): Result<Unit> = runCatching {
        val uid = requireUid()
        db.collection("users").document(uid).collection("notifications").document(notifId)
            .delete()
            .await()
        Unit
    }.onFailure { err ->
        handleFirestoreError(err, OperationType.DELETE, "users/notifications/$notifId")
    }
}
