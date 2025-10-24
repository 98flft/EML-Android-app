package com.dpc.mobilefinance.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DeviceInfo(
    val imei: String,
    val serialNumber: String,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val customerEmail: String? = null,
    val deviceModel: String? = null,
    val deviceBrand: String? = null,
    val androidVersion: String? = null,
    val enrollmentToken: String? = null,
    val enrollmentStatus: EnrollmentStatus = EnrollmentStatus.PENDING,
    val enrollmentDate: Long = System.currentTimeMillis(),
    val lastSyncDate: Long? = null
) : Parcelable

enum class EnrollmentStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    FAILED,
    CANCELLED
}

@Parcelize
data class CustomerInfo(
    val name: String,
    val phone: String,
    val email: String? = null,
    val address: String? = null,
    val idNumber: String? = null
) : Parcelable

@Parcelize
data class EnrollmentResponse(
    val success: Boolean,
    val deviceId: String? = null,
    val enrollmentToken: String? = null,
    val qrCodeData: String? = null,
    val message: String? = null,
    val errorCode: String? = null
) : Parcelable

