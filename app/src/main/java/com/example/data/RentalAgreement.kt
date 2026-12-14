package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.geometry.Offset
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class AgreementStatus(val labelEn: String, val labelMs: String) {
    ACTIVE("Active", "Aktif"),
    RETURNED("Returned", "Dipulangkan"),
    VOID("Void", "Batal");

    companion object {
        fun fromRaw(raw: String): AgreementStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class VehicleCategory(
    val labelEn: String,
    val labelMs: String,
    val excessClauseRm: Double,
    val lateFeePerHourRm: Double
) {
    CAR("Car", "Kereta", 2000.0, 10.0),
    MPV("MPV", "MPV", 2000.0, 10.0),
    VAN("Van", "Van", 2000.0, 20.0),
    MOTORBIKE("Motorbike", "Motosikal", 500.0, 5.0),
    VEHICLE("Vehicle", "Kenderaan", 2000.0, 10.0);

    companion object {
        fun fromRaw(raw: String): VehicleCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CAR
    }
}

@Keep
@IgnoreExtraProperties
data class RentalAgreement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val serialNumber: String = "",
    val status: String = AgreementStatus.ACTIVE.name,
    val hirerName: String = "",
    val hirerAddress: String = "",
    val icOrPassportNo: String = "",
    val telephoneNo: String = "",
    val drivingLicenseNo: String = "",
    val licenseClass: String = "",
    val hotelName: String = "",
    val roomNo: String = "",
    val yearText: String = "2026",
    val takenDate: String = "",
    val takenTime: String = "",
    val returnDate: String = "",
    val returnTime: String = "",
    val days: Long = 1L,
    val vehicleCategory: String = VehicleCategory.CAR.name,
    val vehicleModel: String = "",
    val registrationNo: String = "",
    val dailyRateRm: Double = 0.0,
    val depositRm: Double = 0.0,
    val totalRm: Double = 0.0,
    val lateHours: Long = 0L,
    val lateFeeRm: Double = 0.0,
    val notes: String = "",
    val termsAccepted: Boolean = false,
    val hirerSignature: String = "",
    val authorisedSignature: String = "",
    val authorisedName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): AgreementStatus = AgreementStatus.fromRaw(status)

    fun categoryEnum(): VehicleCategory = VehicleCategory.fromRaw(vehicleCategory)

    fun hasHirerSignature(): Boolean = hirerSignature.isNotBlank()

    fun hasAuthorisedSignature(): Boolean = authorisedSignature.isNotBlank()
}

object SignatureCodec {
    private const val MAX_ENCODED_CHARS = 28000

    fun encodeStrokes(strokes: List<List<Offset>>): String {
        if (strokes.isEmpty()) return ""
        val sb = StringBuilder()
        for ((sIdx, stroke) in strokes.withIndex()) {
            if (stroke.isEmpty()) continue
            if (sIdx > 0 && sb.isNotEmpty()) sb.append('|')
            for ((pIdx, pt) in stroke.withIndex()) {
                val x = pt.x.coerceIn(0f, 1f)
                val y = pt.y.coerceIn(0f, 1f)
                val token = String.format(Locale.US, "%.3f,%.3f", x, y)
                if (sb.length + token.length + 1 > MAX_ENCODED_CHARS) break
                if (pIdx > 0) sb.append(';')
                sb.append(token)
            }
            if (sb.length >= MAX_ENCODED_CHARS) break
        }
        return sb.toString()
    }

    fun decodeStrokes(encoded: String): List<List<Offset>> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split('|').mapNotNull { strokeStr ->
            val pts = strokeStr.split(';').mapNotNull { ptStr ->
                val parts = ptStr.split(',')
                if (parts.size == 2) {
                    val x = parts[0].toFloatOrNull()
                    val y = parts[1].toFloatOrNull()
                    if (x != null && y != null) Offset(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f)) else null
                } else null
            }
            if (pts.isNotEmpty()) pts else null
        }
    }
}

fun formatRm(amount: Double): String = String.format(Locale.US, "RM %.2f", amount)
