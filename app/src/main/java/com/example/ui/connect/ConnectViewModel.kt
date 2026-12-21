package com.example.ui.connect

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.DateUtils
import com.example.data.connect.*
import com.example.data.local.RoutineBlockEntity
import com.example.data.local.UserProfileEntity
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectViewModel(
    private val appContext: Context,
    val myUid: String
) : ViewModel() {
    val repository = RazaberryConnectRepository(appContext)

    private val _selectedFriendUid = MutableStateFlow<String?>(null)
    val selectedFriendUid: StateFlow<String?> = _selectedFriendUid.asStateFlow()

    private val _searchResults = MutableStateFlow<List<PublicProfile>>(emptyList())
    val searchResults: StateFlow<List<PublicProfile>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _connectError = MutableStateFlow<String?>(null)
    val connectError: StateFlow<String?> = _connectError.asStateFlow()

    private val _connectMessage = MutableStateFlow<String?>(null)
    val connectMessage: StateFlow<String?> = _connectMessage.asStateFlow()

    val privacySettings: StateFlow<UserPrivacySettings> = repository.observePrivacySettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPrivacySettings())

    val incomingRequests: StateFlow<List<FriendRequestDoc>> = repository.observeIncomingRequests()
        .catch { err ->
            if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                _connectError.value = friendlyFirestoreMessage(err, "Failed to load incoming requests.")
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val outgoingRequests: StateFlow<List<FriendRequestDoc>> = repository.observeOutgoingRequests()
        .catch { err ->
            if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                _connectError.value = friendlyFirestoreMessage(err, "Failed to load sent requests.")
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val friendships: StateFlow<List<FriendshipDoc>> = repository.observeFriendships()
        .catch { err ->
            if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                _connectError.value = friendlyFirestoreMessage(err, "Failed to load friends list.")
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sharedActivities: StateFlow<List<SharedActivityDoc>> = repository.observeSharedActivities()
        .catch { err ->
            if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                _connectError.value = friendlyFirestoreMessage(err, "Failed to load shared activities.")
            }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<ConnectNotificationDoc>> = repository.observeNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadNotificationCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.readFlag } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val selectedFriendProfile: StateFlow<PublicProfile?> = _selectedFriendUid
        .flatMapLatest { fid ->
            if (fid.isNullOrBlank()) flowOf(null) else repository.observePublicProfile(fid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedFriendSchedules: StateFlow<List<SharedScheduleDay>> = _selectedFriendUid
        .flatMapLatest { fid ->
            if (fid.isNullOrBlank()) flowOf(emptyList()) else repository.observeFriendSchedules(fid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            friendships.collect { list ->
                val current = _selectedFriendUid.value
                val validUids = list.map { it.friendUid(myUid) }.filter { it.isNotBlank() }
                if (current == null || current !in validUids) {
                    _selectedFriendUid.value = validUids.firstOrNull()
                }
            }
        }
    }

    fun selectFriend(friendUid: String) {
        _selectedFriendUid.value = friendUid
    }

    fun clearConnectError() {
        _connectError.value = null
    }

    fun clearConnectMessage() {
        _connectMessage.value = null
    }

    fun syncMyDataToCloud(
        profile: UserProfileEntity,
        selectedDateIso: String,
        allBlocks: List<RoutineBlockEntity>
    ) {
        viewModelScope.launch {
            val todayBlocks = allBlocks.filter { it.dateIso == DateUtils.todayIso() }.sortedBy { it.startMin }
            val nowMin = DateUtils.currentMinutesOfDay()
            val cur = todayBlocks.firstOrNull { nowMin in it.startMin..it.endMin }?.title ?: "Free / Flexible"
            val next = todayBlocks.firstOrNull { it.startMin > nowMin }?.title ?: "Rest & Prep"
            repository.backupWorkspaceSnapshot(profile)
            repository.syncPublicProfile(profile, cur, next)

            val friendUids = friendships.value.map { it.friendUid(myUid) }.filter { it.isNotBlank() }
            val privacy = privacySettings.value
            val datesToPublish = (
                listOf(DateUtils.todayIso(), selectedDateIso) +
                    allBlocks.map { it.dateIso }.distinct().sorted().takeLast(30)
                ).distinct()
            datesToPublish.forEach { d ->
                val dayBlocks = allBlocks.filter { it.dateIso == d }
                if (dayBlocks.isNotEmpty()) {
                    repository.publishSharedScheduleDay(profile.name, d, dayBlocks, privacy, friendUids)
                }
            }
        }
    }

    fun restoreWorkspace(onRestored: (Map<String, Any>) -> Unit) {
        viewModelScope.launch {
            repository.restoreWorkspaceSnapshot()
                .onSuccess { data ->
                    if (data != null) {
                        onRestored(data)
                    }
                }
                .onFailure { err ->
                    _connectError.value = friendlyFirestoreMessage(err, "Could not restore cloud workspace.")
                }
        }
    }

    fun searchFriends(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            _connectError.value = null
            repository.searchProfiles(query)
                .onSuccess { _searchResults.value = it }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Search failed.") }
            _isSearching.value = false
        }
    }

    fun sendFriendRequest(profile: UserProfileEntity, target: PublicProfile) {
        viewModelScope.launch {
            repository.sendFriendRequest(profile.name, profile.inviteCode, target)
                .onSuccess { _connectMessage.value = "Friend request sent to ${target.displayName}!" }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, it.message ?: "Could not send request.") }
        }
    }

    fun acceptRequest(req: FriendRequestDoc) {
        viewModelScope.launch {
            repository.acceptFriendRequest(req)
                .onSuccess { _connectMessage.value = "Connected with ${req.fromName}!" }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Could not accept request.") }
        }
    }

    fun rejectRequest(req: FriendRequestDoc) {
        viewModelScope.launch {
            repository.rejectFriendRequest(req)
                .onSuccess { _connectMessage.value = "Request declined." }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Could not decline request.") }
        }
    }

    fun cancelRequest(req: FriendRequestDoc) {
        viewModelScope.launch {
            repository.cancelFriendRequest(req)
                .onSuccess { _connectMessage.value = "Pending request cancelled." }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Could not cancel request.") }
        }
    }

    fun removeFriend(friendship: FriendshipDoc) {
        viewModelScope.launch {
            val name = friendship.friendName(myUid)
            repository.removeFriendship(friendship)
                .onSuccess { _connectMessage.value = "Disconnected from $name & revoked schedule access." }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Could not disconnect friend.") }
        }
    }

    fun savePrivacy(
        settings: UserPrivacySettings,
        profile: UserProfileEntity,
        selectedDateIso: String,
        allBlocks: List<RoutineBlockEntity>
    ) {
        viewModelScope.launch {
            repository.savePrivacySettings(settings)
                .onSuccess {
                    _connectMessage.value = "Privacy & notification controls updated."
                    val friendUids = friendships.value.map { it.friendUid(myUid) }.filter { it.isNotBlank() }
                    val dates = listOf(DateUtils.todayIso(), selectedDateIso).distinct()
                    dates.forEach { d ->
                        val dayBlocks = allBlocks.filter { it.dateIso == d }
                        if (dayBlocks.isNotEmpty()) {
                            repository.publishSharedScheduleDay(profile.name, d, dayBlocks, settings, friendUids)
                        }
                    }
                }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Failed to update privacy settings.") }
        }
    }

    fun proposeSharedActivity(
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
    ) {
        viewModelScope.launch {
            repository.proposeSharedActivity(
                myName, friendUid, friendName, title, description, location, category, dateIso, startMin, endMin
            )
                .onSuccess { _connectMessage.value = "Invitation sent! Waiting for mutual approval before adding." }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, it.message ?: "Failed to propose activity.") }
        }
    }

    fun respondSharedActivity(activity: SharedActivityDoc, myName: String, approve: Boolean) {
        viewModelScope.launch {
            repository.respondToSharedActivity(activity, myName, approve)
                .onSuccess {
                    _connectMessage.value = if (approve) "Approved! Will sync once both confirm." else "Shared activity declined."
                }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Failed to update activity.") }
        }
    }

    fun requestChangeOrCancel(
        activity: SharedActivityDoc,
        myName: String,
        cancel: Boolean,
        newStartMin: Int = activity.startMin,
        newEndMin: Int = activity.endMin,
        newDateIso: String = activity.dateIso
    ) {
        viewModelScope.launch {
            repository.requestChangeOrCancelActivity(activity, myName, cancel, newStartMin, newEndMin, newDateIso)
                .onSuccess {
                    _connectMessage.value = if (cancel) "Shared activity cancelled & friend notified." else "Time change proposed — waiting for friend confirmation."
                }
                .onFailure { _connectError.value = friendlyFirestoreMessage(it, "Failed to update shared activity.") }
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { repository.markNotificationRead(notifId) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead(notifications.value) }
    }

    fun deleteNotification(notifId: String) {
        viewModelScope.launch { repository.deleteNotification(notifId) }
    }

    companion object {
        fun factory(appContext: Context, uid: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ConnectViewModel(appContext.applicationContext, uid) as T
                }
            }
    }
}
