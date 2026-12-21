package com.example.data.her

import android.content.Context
import com.example.R
import com.example.core.DateUtils
import com.example.data.connect.OperationType
import com.example.data.connect.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

/**
 * Strictly private, owner-isolated repository for RAZABERRY HER.
 * NEVER writes to or reads from publicProfiles, sharedSchedules, or sharedActivities.
 */
class HerRepository(context: Context) {
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    private fun requireUid(): String =
        FirebaseAuth.getInstance().currentUser?.uid
            ?: throw IllegalStateException("Please sign in to sync private HER records.")

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    fun observeGenderPref(): Flow<GenderPreferenceDoc> {
        val uid = requireUid()
        return userRoot(uid).collection("user_gender_preferences").document("main")
            .snapshots()
            .map { it.toObject(GenderPreferenceDoc::class.java) ?: GenderPreferenceDoc(ownerUid = uid) }
            .catch { err ->
                if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                    handleFirestoreError(err, OperationType.GET, "users/$uid/user_gender_preferences/main")
                }
                emit(GenderPreferenceDoc(ownerUid = uid))
            }
    }

    suspend fun saveGenderPref(gender: String, herEnabled: Boolean): Result<Unit> = runCatching {
        val uid = requireUid()
        userRoot(uid).collection("user_gender_preferences").document("main")
            .set(
                mapOf(
                    "ownerUid" to uid,
                    "gender" to gender,
                    "herEnabled" to (herEnabled && gender == "Female"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.WRITE, "user_gender_preferences") }

    fun observeMenstrualProfile(): Flow<MenstrualProfileDoc> {
        val uid = requireUid()
        return userRoot(uid).collection("menstrual_profiles").document("main")
            .snapshots()
            .map { it.toObject(MenstrualProfileDoc::class.java) ?: MenstrualProfileDoc(ownerUid = uid) }
            .catch { err ->
                if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                    handleFirestoreError(err, OperationType.GET, "users/$uid/menstrual_profiles/main")
                }
                emit(MenstrualProfileDoc(ownerUid = uid))
            }
    }

    suspend fun saveMenstrualProfile(doc: MenstrualProfileDoc): Result<Unit> = runCatching {
        val uid = requireUid()
        val safeRegularity = if (doc.regularity in listOf("Regular", "Irregular", "Unsure", "Skipped")) doc.regularity else "Skipped"
        userRoot(uid).collection("menstrual_profiles").document("main")
            .set(
                mapOf(
                    "ownerUid" to uid,
                    "age" to doc.age.coerceIn(0, 120),
                    "currentlyMenstruates" to doc.currentlyMenstruates,
                    "lastPeriodStartIso" to doc.lastPeriodStartIso.take(10),
                    "avgCycleLength" to doc.avgCycleLength.coerceIn(18, 60),
                    "avgPeriodDuration" to doc.avgPeriodDuration.coerceIn(1, 14),
                    "regularity" to safeRegularity,
                    "commonSymptoms" to doc.commonSymptoms.take(240),
                    "onboardingCompleted" to doc.onboardingCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        // Update cycle prediction estimate
        if (doc.currentlyMenstruates && doc.lastPeriodStartIso.length == 10) {
            val estStart = DateUtils.addDaysIso(doc.lastPeriodStartIso, doc.avgCycleLength.coerceIn(21, 45))
            val confidence = when {
                safeRegularity == "Irregular" -> "LOW"
                safeRegularity == "Regular" -> "MODERATE"
                else -> "INSUFFICIENT_DATA"
            }
            userRoot(uid).collection("cycle_predictions").document("next")
                .set(
                    mapOf(
                        "ownerUid" to uid,
                        "estimatedStartIso" to estStart,
                        "estimatedDurationDays" to doc.avgPeriodDuration.coerceIn(2, 10),
                        "confidence" to confidence,
                        "note" to if (safeRegularity == "Irregular")
                            "Estimate only — calendar predictions are less reliable for irregular cycles."
                        else "Estimate only — individual cycles vary naturally.",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.WRITE, "menstrual_profiles") }

    fun observeCycleRecords(): Flow<List<MenstrualCycleRecordDoc>> {
        val uid = requireUid()
        return userRoot(uid).collection("menstrual_cycle_records")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(MenstrualCycleRecordDoc::class.java) }
                    .sortedByDescending { it.startDateIso }
            }
            .catch { err ->
                if (err !is CancellationException || err.cause is FirebaseFirestoreException) {
                    handleFirestoreError(err, OperationType.LIST, "menstrual_cycle_records")
                }
                emit(emptyList())
            }
    }

    suspend fun saveCycleRecord(startIso: String, endIso: String, existingId: String = ""): Result<Unit> = runCatching {
        val uid = requireUid()
        val id = existingId.ifBlank { "cyc_${startIso.replace("-", "")}" }
        val dur = if (endIso.length == 10) (DateUtils.daysBetween(startIso, endIso) + 1).coerceIn(1, 14) else 0
        userRoot(uid).collection("menstrual_cycle_records").document(id)
            .set(
                mapOf(
                    "ownerUid" to uid,
                    "startDateIso" to startIso.take(10),
                    "endDateIso" to endIso.take(10),
                    "cycleLengthDays" to 0,
                    "periodDurationDays" to dur,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.WRITE, "menstrual_cycle_records") }

    suspend fun deleteCycleRecord(recordId: String): Result<Unit> = runCatching {
        val uid = requireUid()
        userRoot(uid).collection("menstrual_cycle_records").document(recordId).delete().await()
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.DELETE, "menstrual_cycle_records/$recordId") }

    fun observePeriodLogs(): Flow<List<PeriodLogDoc>> {
        val uid = requireUid()
        return userRoot(uid).collection("period_logs")
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(PeriodLogDoc::class.java) }.sortedByDescending { it.dateIso } }
            .catch { emit(emptyList()) }
    }

    suspend fun savePeriodLog(dateIso: String, flow: String, notes: String): Result<Unit> = runCatching {
        val uid = requireUid()
        val safeFlow = if (flow in listOf("None", "Light", "Medium", "Heavy")) flow else "None"
        userRoot(uid).collection("period_logs").document(dateIso.replace("-", "_"))
            .set(
                mapOf(
                    "ownerUid" to uid,
                    "dateIso" to dateIso.take(10),
                    "flow" to safeFlow,
                    "notes" to notes.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.WRITE, "period_logs") }

    fun observeWellnessLogs(): Flow<List<DailyWellnessLogDoc>> {
        val uid = requireUid()
        return userRoot(uid).collection("daily_wellness_logs")
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toObject(DailyWellnessLogDoc::class.java) }.sortedByDescending { it.dateIso } }
            .catch { emit(emptyList()) }
    }

    suspend fun saveWellnessLog(log: DailyWellnessLogDoc): Result<Unit> = runCatching {
        val uid = requireUid()
        userRoot(uid).collection("daily_wellness_logs").document(log.dateIso)
            .set(
                mapOf(
                    "ownerUid" to uid,
                    "dateIso" to log.dateIso,
                    "energyLevel" to log.energyLevel.coerceIn(0, 5),
                    "mood" to log.mood.take(40),
                    "sleepQuality" to log.sleepQuality.coerceIn(0, 5),
                    "discomfortLevel" to log.discomfortLevel.coerceIn(0, 5),
                    "stressLevel" to log.stressLevel.coerceIn(0, 5),
                    "exerciseComfort" to log.exerciseComfort.take(30),
                    "symptoms" to log.symptoms.take(240),
                    "notes" to log.notes.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.WRITE, "daily_wellness_logs") }

    suspend fun deleteWellnessLog(dateIso: String): Result<Unit> = runCatching {
        val uid = requireUid()
        userRoot(uid).collection("daily_wellness_logs").document(dateIso).delete().await()
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.DELETE, "daily_wellness_logs/$dateIso") }

    fun observePredictions(): Flow<CyclePredictionDoc?> {
        val uid = requireUid()
        return userRoot(uid).collection("cycle_predictions").document("next")
            .snapshots()
            .map { it.toObject(CyclePredictionDoc::class.java) }
            .catch { emit(null) }
    }

    fun observeWellnessPreferences(): Flow<WellnessPreferencesDoc> {
        val uid = requireUid()
        return userRoot(uid).collection("wellness_preferences").document("main")
            .snapshots()
            .map { it.toObject(WellnessPreferencesDoc::class.java) ?: WellnessPreferencesDoc(ownerUid = uid) }
            .catch { emit(WellnessPreferencesDoc(ownerUid = uid)) }
    }

    suspend fun saveWellnessPreferences(prefs: WellnessPreferencesDoc): Result<Unit> = runCatching {
        val uid = requireUid()
        val safeMode = if (prefs.scheduleMode in listOf("NORMAL", "LIGHTER", "AI_OPTIMIZED", "CUSTOM")) prefs.scheduleMode else "NORMAL"
        userRoot(uid).collection("wellness_preferences").document("main")
            .set(
                mapOf(
                    "ownerUid" to uid,
                    "notificationsEnabled" to prefs.notificationsEnabled,
                    "discreetNotifications" to prefs.discreetNotifications,
                    "notifyUpcoming" to prefs.notifyUpcoming,
                    "notifyPrep" to prefs.notifyPrep,
                    "notifyLogging" to prefs.notifyLogging,
                    "notifyWellnessCheckIn" to prefs.notifyWellnessCheckIn,
                    "notifyMedication" to prefs.notifyMedication,
                    "scheduleMode" to safeMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }.onFailure { handleFirestoreError(it, OperationType.WRITE, "wellness_preferences") }

    /** Permanently deletes all RAZABERRY HER records belonging to this user. */
    suspend fun deleteAllHerData(): Result<Unit> = runCatching {
        val uid = requireUid()
        val root = userRoot(uid)
        val collections = listOf(
            "menstrual_profiles",
            "menstrual_cycle_records",
            "period_logs",
            "daily_wellness_logs",
            "cycle_predictions",
            "wellness_preferences"
        )
        for (col in collections) {
            val snap = root.collection(col).get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            if (!snap.isEmpty) batch.commit().await()
        }
        saveGenderPref("Female", herEnabled = false).getOrThrow()
    }.onFailure { handleFirestoreError(it, OperationType.DELETE, "her_all") }

    companion object {
        fun computeInsights(
            records: List<MenstrualCycleRecordDoc>,
            wellnessLogs: List<DailyWellnessLogDoc>,
            regularity: String
        ): HerCycleInsights {
            val sorted = records.sortedBy { it.startDateIso }
            val gaps = mutableListOf<Int>()
            for (i in 1 until sorted.size) {
                val diff = DateUtils.daysBetween(sorted[i - 1].startDateIso, sorted[i].startDateIso)
                if (diff in 18..60) gaps.add(diff)
            }
            val durations = sorted.map { it.periodDurationDays }.filter { it in 1..14 }
            val avgLen = if (gaps.isNotEmpty()) gaps.average().toInt() else null
            val avgDur = if (durations.isNotEmpty()) durations.average().toInt() else null
            val variability = if (gaps.size >= 2) {
                val max = gaps.maxOrNull() ?: 0
                val min = gaps.minOrNull() ?: 0
                abs(max - min)
            } else null

            val symptomCounts = mutableMapOf<String, Int>()
            wellnessLogs.forEach { log ->
                log.symptoms.split(",").map { it.trim() }.filter { it.isNotBlank() && it != "None" }
                    .forEach { s -> symptomCounts[s] = (symptomCounts[s] ?: 0) + 1 }
            }
            val top = symptomCounts.entries.sortedByDescending { it.value }.take(4).map { it.key }
            val conf = when {
                gaps.size < 2 -> "Insufficient data for reliable estimates"
                regularity == "Irregular" || (variability ?: 0) >= 8 -> "Low reliability (variable cycles)"
                else -> "Moderate estimate based on ${sorted.size} records"
            }
            return HerCycleInsights(
                recordCount = sorted.size,
                avgCycleLength = avgLen,
                avgPeriodDuration = avgDur,
                variabilityDays = variability,
                topSymptoms = top,
                confidenceLabel = conf,
                disclaimer = "Descriptive insights only — not a medical diagnosis. Consider speaking with a healthcare professional for persistent concerns, unusually severe discomfort, or significant cycle changes."
            )
        }
    }
}
