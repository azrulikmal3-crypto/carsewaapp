package com.example.export

import android.content.Context
import android.net.Uri
import com.example.data.RentalAgreement
import com.example.print.RentalMemorandumPrinter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object AgreementZipExporter {

    suspend fun exportToUri(
        context: Context,
        destinationUri: Uri,
        agreements: List<RentalAgreement>
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            resolver.openOutputStream(destinationUri)?.use { out ->
                ZipOutputStream(BufferedOutputStream(out)).use { zos ->
                    // 1. Spreadsheet-ready CSV ledger
                    zos.putNextEntry(ZipEntry("rental_agreements_ledger.csv"))
                    zos.write(buildCsv(agreements).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    // 2. Individual A4 PDF memorandums
                    val usedNames = mutableSetOf<String>()
                    agreements.forEachIndexed { idx, agreement ->
                        val safeSerial = agreement.serialNumber
                            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                            .ifBlank { "memo_${idx + 1}" }
                        var filename = "memorandums/Memorandum_NO_${safeSerial}.pdf"
                        if (!usedNames.add(filename)) {
                            filename = "memorandums/Memorandum_NO_${safeSerial}_${idx + 1}.pdf"
                            usedNames.add(filename)
                        }
                        val pdfBytes = RentalMemorandumPrinter.generatePdfBytes(agreement)
                        zos.putNextEntry(ZipEntry(filename))
                        zos.write(pdfBytes)
                        zos.closeEntry()
                    }
                }
            } ?: error("Unable to open destination output stream.")
            Result.success(agreements.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildCsv(agreements: List<RentalAgreement>): String {
        val sb = StringBuilder()
        // UTF-8 BOM for clean Excel compatibility
        sb.append('\uFEFF')
        sb.appendLine(
            "Serial No,Status,Year,Hirer Name,IC / Passport,Telephone,Address,License No,Class," +
                "Hotel,Room,Category,Vehicle Model,Reg No,Taken Date,Taken Time,Return Date,Return Time," +
                "Days,Daily Rate RM,Deposit RM,Late Hours,Late Fee RM,Total RM,Terms Accepted,Notes"
        )
        for (a in agreements) {
            val row = listOf(
                a.serialNumber,
                a.status,
                a.yearText,
                a.hirerName,
                a.icOrPassportNo,
                a.telephoneNo,
                a.hirerAddress,
                a.drivingLicenseNo,
                a.licenseClass,
                a.hotelName,
                a.roomNo,
                a.categoryEnum().labelEn,
                a.vehicleModel,
                a.registrationNo,
                a.takenDate,
                a.takenTime,
                a.returnDate,
                a.returnTime,
                a.days.toString(),
                String.format(Locale.US, "%.2f", a.dailyRateRm),
                String.format(Locale.US, "%.2f", a.depositRm),
                a.lateHours.toString(),
                String.format(Locale.US, "%.2f", a.lateFeeRm),
                String.format(Locale.US, "%.2f", a.totalRm),
                if (a.termsAccepted) "YES" else "NO",
                a.notes
            ).joinToString(",") { csvEscape(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val cleaned = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (cleaned.contains(',') || cleaned.contains('"')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
