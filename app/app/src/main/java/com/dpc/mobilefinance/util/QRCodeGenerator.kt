package com.dpc.mobilefinance.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.*

object QRCodeGenerator {
    
    fun generateQRCode(
        data: String,
        width: Int = 512,
        height: Int = 512,
        errorCorrectionLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): Bitmap? {
        return try {
            val writer = QRCodeWriter()
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java)
            hints[EncodeHintType.ERROR_CORRECTION] = errorCorrectionLevel
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            hints[EncodeHintType.MARGIN] = 1
            
            val bitMatrix = writer.encode(data, BarcodeFormat.QR_CODE, width, height, hints)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(
                        x, y,
                        if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
                    )
                }
            }
            
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    fun generateEnrollmentQRCode(
        imei: String,
        serialNumber: String,
        enrollmentToken: String? = null
    ): Bitmap? {
        val qrData = buildEnrollmentQRData(imei, serialNumber, enrollmentToken)
        return generateQRCode(qrData)
    }
    
    private fun buildEnrollmentQRData(
        imei: String,
        serialNumber: String,
        enrollmentToken: String?
    ): String {
        val timestamp = System.currentTimeMillis()
        val data = mapOf(
            "type" to "DPC_ENROLLMENT",
            "imei" to imei,
            "serial" to serialNumber,
            "token" to (enrollmentToken ?: "default"),
            "timestamp" to timestamp,
            "version" to "1.0"
        )
        
        // Convert to URL-encoded string for QR code
        return data.entries.joinToString("&") { "${it.key}=${it.value}" }
    }
    
    fun generateLicenseKey(
        imei: String,
        serialNumber: String,
        customerInfo: String? = null
    ): String {
        val timestamp = System.currentTimeMillis()
        val data = "$imei:$serialNumber:$timestamp:${customerInfo ?: "default"}"
        
        // Simple hash-based license key (in production, use proper encryption)
        return "DPC-${data.hashCode().toString(16).uppercase()}"
    }
    
    fun validateQRCodeData(qrData: String): Boolean {
        return try {
            val parts = qrData.split("&")
            val dataMap = parts.associate { part ->
                val keyValue = part.split("=")
                keyValue[0] to keyValue.getOrNull(1) ?: ""
            }
            
            // Validate required fields
            dataMap.containsKey("type") &&
            dataMap.containsKey("imei") &&
            dataMap.containsKey("serial") &&
            dataMap["type"] == "DPC_ENROLLMENT"
        } catch (e: Exception) {
            false
        }
    }
    
    fun parseQRCodeData(qrData: String): Map<String, String>? {
        return try {
            val parts = qrData.split("&")
            parts.associate { part ->
                val keyValue = part.split("=")
                keyValue[0] to keyValue.getOrNull(1) ?: ""
            }
        } catch (e: Exception) {
            null
        }
    }
}

