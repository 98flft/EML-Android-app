package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DeviceWipeCommand(
    val id: String,
    val deviceId: String,
    val wipeType: WipeType,
    val reason: WipeReason,
    val initiatedBy: String,
    val initiatedAt: Long = System.currentTimeMillis(),
    val status: WipeStatus = WipeStatus.PENDING,
    val confirmationRequired: Boolean = true,
    val confirmationCode: String? = null,
    val estimatedDuration: Long = 0L, // in milliseconds
    val backupData: Boolean = false,
    val preserveSystemApps: Boolean = true,
    val customMessage: String? = null,
    val emergencyContact: String? = null
) : Parcelable

enum class WipeType {
    FACTORY_RESET,           // Complete factory reset
    SELECTIVE_WIPE,          // Wipe only user data
    SECURE_WIPE,            // Secure wipe with data overwriting
    REMOTE_WIPE,            // Remote wipe via network
    EMERGENCY_WIPE          // Emergency wipe for theft scenarios
}

enum class WipeReason {
    THEFT,                  // Device stolen
    LOSS,                   // Device lost
    PERMANENT_DEFAULT,      // Permanent payment default
    SECURITY_BREACH,        // Security compromise
    EMPLOYEE_TERMINATION,   // Employee leaving
    DEVICE_RETIREMENT,      // Device end of life
    COMPLIANCE_REQUIREMENT, // Regulatory compliance
    USER_REQUEST           // User requested wipe
}

enum class WipeStatus {
    PENDING,                // Wipe command received
    CONFIRMATION_REQUIRED,  // Waiting for confirmation
    CONFIRMED,              // Confirmation received
    IN_PROGRESS,            // Wipe in progress
    COMPLETED,              // Wipe completed successfully
    FAILED,                 // Wipe failed
    CANCELLED,              // Wipe cancelled
    PARTIAL                 // Partial wipe completed
}

@Parcelize
data class WipeConfirmation(
    val commandId: String,
    val deviceId: String,
    val confirmationCode: String,
    val confirmedBy: String,
    val confirmedAt: Long = System.currentTimeMillis(),
    val additionalNotes: String? = null
) : Parcelable

@Parcelize
data class WipeProgress(
    val commandId: String,
    val deviceId: String,
    val status: WipeStatus,
    val progressPercentage: Int = 0,
    val currentStep: String? = null,
    val estimatedTimeRemaining: Long = 0L,
    val lastUpdated: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
) : Parcelable

@Parcelize
data class WipeResult(
    val commandId: String,
    val deviceId: String,
    val status: WipeStatus,
    val completedAt: Long = System.currentTimeMillis(),
    val duration: Long = 0L,
    val dataWiped: WipeDataSummary? = null,
    val errorDetails: String? = null,
    val recoveryPossible: Boolean = false
) : Parcelable

@Parcelize
data class WipeDataSummary(
    val userDataWiped: Boolean = false,
    val systemDataWiped: Boolean = false,
    val cacheCleared: Boolean = false,
    val accountsRemoved: Boolean = false,
    val appsUninstalled: Boolean = false,
    val mediaFilesDeleted: Boolean = false,
    val contactsRemoved: Boolean = false,
    val messagesDeleted: Boolean = false,
    val callLogsCleared: Boolean = false,
    val browserDataCleared: Boolean = false,
    val totalDataSize: Long = 0L,
    val filesDeleted: Int = 0
) : Parcelable

@Parcelize
data class WipeSafetyCheck(
    val deviceId: String,
    val batteryLevel: Int,
    val isCharging: Boolean,
    val networkConnected: Boolean,
    val storageSpace: Long,
    val canPerformWipe: Boolean,
    val warnings: List<String> = emptyList(),
    val recommendations: List<String> = emptyList()
) : Parcelable

@Parcelize
data class EmergencyWipeRequest(
    val deviceId: String,
    val reason: WipeReason,
    val emergencyCode: String,
    val contactInfo: String,
    val location: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val requiresImmediateAction: Boolean = true
) : Parcelable

