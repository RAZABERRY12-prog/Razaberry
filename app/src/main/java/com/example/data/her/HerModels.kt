package com.example.data.her

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class GenderPreferenceDoc(
    val ownerUid: String = "",
    val gender: String = "Prefer not to say", // "Male" | "Female" | "Non-binary" | "Prefer not to say"
    val herEnabled: Boolean = false,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenstrualProfileDoc(
    val ownerUid: String = "",
    val age: Int = 0,
    val currentlyMenstruates: Boolean = false,
    val lastPeriodStartIso: String = "",
    val avgCycleLength: Int = 28,
    val avgPeriodDuration: Int = 5,
    val regularity: String = "Skipped", // "Regular" | "Irregular" | "Unsure" | "Skipped"
    val commonSymptoms: String = "",
    val onboardingCompleted: Boolean = false,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MenstrualCycleRecordDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val startDateIso: String = "",
    val endDateIso: String = "",
    val cycleLengthDays: Int = 0,
    val periodDurationDays: Int = 0,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PeriodLogDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val dateIso: String = "",
    val flow: String = "Medium", // "None" | "Light" | "Medium" | "Heavy"
    val notes: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyWellnessLogDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val dateIso: String = "",
    val energyLevel: Int = 3,      // 0 (skipped)..5
    val mood: String = "Calm",
    val sleepQuality: Int = 3,     // 0..5
    val discomfortLevel: Int = 1,  // 0..5
    val stressLevel: Int = 2,      // 0..5
    val exerciseComfort: String = "Normal", // "Normal" | "Light" | "Mobility" | "Recovery" | "Rest"
    val symptoms: String = "",
    val notes: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CyclePredictionDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val estimatedStartIso: String = "",
    val estimatedDurationDays: Int = 5,
    val confidence: String = "INSUFFICIENT_DATA", // "LOW" | "MODERATE" | "INSUFFICIENT_DATA"
    val note: String = "",
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WellnessPreferencesDoc(
    val ownerUid: String = "",
    val notificationsEnabled: Boolean = false,
    val discreetNotifications: Boolean = true,
    val notifyUpcoming: Boolean = false,
    val notifyPrep: Boolean = false,
    val notifyLogging: Boolean = false,
    val notifyWellnessCheckIn: Boolean = false,
    val notifyMedication: Boolean = false,
    val scheduleMode: String = "NORMAL", // "NORMAL" | "LIGHTER" | "AI_OPTIMIZED" | "CUSTOM"
    val updatedAt: Timestamp? = null
)

data class HerCycleInsights(
    val recordCount: Int,
    val avgCycleLength: Int?,
    val avgPeriodDuration: Int?,
    val variabilityDays: Int?,
    val topSymptoms: List<String>,
    val confidenceLabel: String,
    val disclaimer: String
)
