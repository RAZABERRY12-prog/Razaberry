package com.example.ui.her

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.connect.friendlyFirestoreMessage
import com.example.data.her.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class HerViewModel(
    appContext: Context,
    val myUid: String
) : ViewModel() {
    val repository = HerRepository(appContext)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    val genderPref: StateFlow<GenderPreferenceDoc> = repository.observeGenderPref()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GenderPreferenceDoc(ownerUid = myUid))

    val menstrualProfile: StateFlow<MenstrualProfileDoc> = repository.observeMenstrualProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MenstrualProfileDoc(ownerUid = myUid))

    val cycleRecords: StateFlow<List<MenstrualCycleRecordDoc>> = repository.observeCycleRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val periodLogs: StateFlow<List<PeriodLogDoc>> = repository.observePeriodLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wellnessLogs: StateFlow<List<DailyWellnessLogDoc>> = repository.observeWellnessLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val prediction: StateFlow<CyclePredictionDoc?> = repository.observePredictions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val preferences: StateFlow<WellnessPreferencesDoc> = repository.observeWellnessPreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WellnessPreferencesDoc(ownerUid = myUid))

    val insights: StateFlow<HerCycleInsights> = combine(
        cycleRecords,
        wellnessLogs,
        menstrualProfile
    ) { recs, logs, prof ->
        HerRepository.computeInsights(recs, logs, prof.regularity)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        HerRepository.computeInsights(emptyList(), emptyList(), "Skipped")
    )

    fun clearMessage() { _message.value = null }
    fun clearError() { _error.value = null }

    fun setHerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.saveGenderPref("Female", enabled)
                .onSuccess { _message.value = if (enabled) "RAZABERRY HER enabled privately." else "RAZABERRY HER disabled." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not update module preference.") }
        }
    }

    fun saveOnboarding(profile: MenstrualProfileDoc, prefs: WellnessPreferencesDoc) {
        viewModelScope.launch {
            repository.saveGenderPref("Female", true)
            repository.saveMenstrualProfile(profile.copy(onboardingCompleted = true))
                .onSuccess {
                    repository.saveWellnessPreferences(prefs)
                    _message.value = "Private wellness profile saved."
                }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not save profile.") }
        }
    }

    fun saveCycleRecord(startIso: String, endIso: String, existingId: String = "") {
        viewModelScope.launch {
            repository.saveCycleRecord(startIso, endIso, existingId)
                .onSuccess { _message.value = "Period record saved privately." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not save record.") }
        }
    }

    fun deleteCycleRecord(recordId: String) {
        viewModelScope.launch {
            repository.deleteCycleRecord(recordId)
                .onSuccess { _message.value = "Record deleted." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not delete record.") }
        }
    }

    fun savePeriodLog(dateIso: String, flow: String, notes: String) {
        viewModelScope.launch {
            repository.savePeriodLog(dateIso, flow, notes)
                .onSuccess { _message.value = "Period log saved." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not save flow log.") }
        }
    }

    fun saveWellnessLog(log: DailyWellnessLogDoc) {
        viewModelScope.launch {
            repository.saveWellnessLog(log)
                .onSuccess { _message.value = "Daily wellness check-in saved." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not save check-in.") }
        }
    }

    fun deleteWellnessLog(dateIso: String) {
        viewModelScope.launch {
            repository.deleteWellnessLog(dateIso)
                .onSuccess { _message.value = "Check-in removed." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not remove check-in.") }
        }
    }

    fun savePreferences(prefs: WellnessPreferencesDoc) {
        viewModelScope.launch {
            repository.saveWellnessPreferences(prefs)
                .onSuccess { _message.value = "Private reminders & schedule preference updated." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not save preferences.") }
        }
    }

    fun wipeAllHerRecords() {
        viewModelScope.launch {
            repository.deleteAllHerData()
                .onSuccess { _message.value = "All RAZABERRY HER records permanently deleted." }
                .onFailure { _error.value = friendlyFirestoreMessage(it, "Could not delete all records.") }
        }
    }

    companion object {
        fun factory(appContext: Context, uid: String): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HerViewModel(appContext.applicationContext, uid) as T
                }
            }
    }
}
