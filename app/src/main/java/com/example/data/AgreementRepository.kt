package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AgreementRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing agreements.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    fun observeAgreements(userId: String): Flow<List<RentalAgreement>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/agreements"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("agreements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RentalAgreement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createAgreement(agreement: RentalAgreement): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/agreements"
        return try {
            val uid = requireUserId()
            validateAgreementInputs(agreement)

            val docRef = db.collection("users").document(uid).collection("agreements").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "serialNumber" to agreement.serialNumber.trim().take(40),
                "status" to AgreementStatus.ACTIVE.name,
                "hirerName" to agreement.hirerName.trim().take(120),
                "hirerAddress" to agreement.hirerAddress.trim().take(300),
                "icOrPassportNo" to agreement.icOrPassportNo.trim().take(60),
                "telephoneNo" to agreement.telephoneNo.trim().take(40),
                "drivingLicenseNo" to agreement.drivingLicenseNo.trim().take(60),
                "licenseClass" to agreement.licenseClass.trim().take(30),
                "hotelName" to agreement.hotelName.trim().take(120),
                "roomNo" to agreement.roomNo.trim().take(40),
                "yearText" to agreement.yearText.trim().take(10),
                "takenDate" to agreement.takenDate.trim().take(40),
                "takenTime" to agreement.takenTime.trim().take(20),
                "returnDate" to agreement.returnDate.trim().take(40),
                "returnTime" to agreement.returnTime.trim().take(20),
                "days" to agreement.days.coerceIn(0L, 3650L),
                "vehicleCategory" to agreement.categoryEnum().name,
                "vehicleModel" to agreement.vehicleModel.trim().take(100),
                "registrationNo" to agreement.registrationNo.trim().uppercase().take(30),
                "dailyRateRm" to agreement.dailyRateRm.coerceIn(0.0, 1_000_000.0),
                "depositRm" to agreement.depositRm.coerceIn(0.0, 1_000_000.0),
                "totalRm" to agreement.totalRm.coerceIn(0.0, 10_000_000.0),
                "lateHours" to agreement.lateHours.coerceIn(0L, 10_000L),
                "lateFeeRm" to agreement.lateFeeRm.coerceIn(0.0, 1_000_000.0),
                "notes" to agreement.notes.trim().take(1000),
                "termsAccepted" to agreement.termsAccepted,
                "hirerSignature" to agreement.hirerSignature.take(30_000),
                "authorisedSignature" to agreement.authorisedSignature.take(30_000),
                "authorisedName" to agreement.authorisedName.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAgreement(agreement: RentalAgreement): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/agreements/${agreement.id}"
        return try {
            val uid = requireUserId()
            require(agreement.id.isNotBlank()) { "Agreement ID must not be blank for update." }
            validateAgreementInputs(agreement)

            val docRef = db.collection("users").document(uid)
                .collection("agreements").document(agreement.id)
            docPath = docRef.path

            val updates = mapOf(
                "serialNumber" to agreement.serialNumber.trim().take(40),
                "hirerName" to agreement.hirerName.trim().take(120),
                "hirerAddress" to agreement.hirerAddress.trim().take(300),
                "icOrPassportNo" to agreement.icOrPassportNo.trim().take(60),
                "telephoneNo" to agreement.telephoneNo.trim().take(40),
                "drivingLicenseNo" to agreement.drivingLicenseNo.trim().take(60),
                "licenseClass" to agreement.licenseClass.trim().take(30),
                "hotelName" to agreement.hotelName.trim().take(120),
                "roomNo" to agreement.roomNo.trim().take(40),
                "yearText" to agreement.yearText.trim().take(10),
                "takenDate" to agreement.takenDate.trim().take(40),
                "takenTime" to agreement.takenTime.trim().take(20),
                "returnDate" to agreement.returnDate.trim().take(40),
                "returnTime" to agreement.returnTime.trim().take(20),
                "days" to agreement.days.coerceIn(0L, 3650L),
                "vehicleCategory" to agreement.categoryEnum().name,
                "vehicleModel" to agreement.vehicleModel.trim().take(100),
                "registrationNo" to agreement.registrationNo.trim().uppercase().take(30),
                "dailyRateRm" to agreement.dailyRateRm.coerceIn(0.0, 1_000_000.0),
                "depositRm" to agreement.depositRm.coerceIn(0.0, 1_000_000.0),
                "totalRm" to agreement.totalRm.coerceIn(0.0, 10_000_000.0),
                "lateHours" to agreement.lateHours.coerceIn(0L, 10_000L),
                "lateFeeRm" to agreement.lateFeeRm.coerceIn(0.0, 1_000_000.0),
                "notes" to agreement.notes.trim().take(1000),
                "termsAccepted" to agreement.termsAccepted,
                "hirerSignature" to agreement.hirerSignature.take(30_000),
                "authorisedSignature" to agreement.authorisedSignature.take(30_000),
                "authorisedName" to agreement.authorisedName.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeReturn(
        agreementId: String,
        returnDate: String,
        returnTime: String,
        days: Long,
        lateHours: Long,
        lateFeeRm: Double,
        totalRm: Double,
        notes: String,
        hirerSignature: String,
        authorisedSignature: String,
        authorisedName: String
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/agreements/$agreementId"
        return try {
            val uid = requireUserId()
            require(agreementId.isNotBlank()) { "Agreement ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("agreements").document(agreementId)
            docPath = docRef.path

            val updates = mapOf(
                "status" to AgreementStatus.RETURNED.name,
                "returnDate" to returnDate.trim().take(40),
                "returnTime" to returnTime.trim().take(20),
                "days" to days.coerceIn(0L, 3650L),
                "lateHours" to lateHours.coerceIn(0L, 10_000L),
                "lateFeeRm" to lateFeeRm.coerceIn(0.0, 1_000_000.0),
                "totalRm" to totalRm.coerceIn(0.0, 10_000_000.0),
                "notes" to notes.trim().take(1000),
                "hirerSignature" to hirerSignature.take(30_000),
                "authorisedSignature" to authorisedSignature.take(30_000),
                "authorisedName" to authorisedName.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun voidAgreement(agreementId: String, reasonNote: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/agreements/$agreementId"
        return try {
            val uid = requireUserId()
            require(agreementId.isNotBlank()) { "Agreement ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("agreements").document(agreementId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "status" to AgreementStatus.VOID.name,
                    "notes" to reasonNote.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAgreement(agreementId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/agreements/$agreementId"
        return try {
            val uid = requireUserId()
            require(agreementId.isNotBlank()) { "Agreement ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("agreements").document(agreementId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun validateAgreementInputs(agreement: RentalAgreement) {
        require(agreement.serialNumber.trim().isNotEmpty()) { "Serial No. is required." }
        require(agreement.hirerName.trim().isNotEmpty()) { "Hirer Name / Nama is required." }
        require(agreement.icOrPassportNo.trim().isNotEmpty()) { "I/C or Passport No. / No. KP is required." }
        require(agreement.telephoneNo.trim().isNotEmpty()) { "Telephone No. / No. Telefon is required." }
        require(agreement.takenDate.trim().isNotEmpty()) { "Taken / Ambil Date is required." }
        require(agreement.registrationNo.trim().isNotEmpty()) { "Vehicle Reg. No. / No. Kereta is required." }
        require(agreement.yearText.trim().length >= 2) { "Year / Tahun is required." }
    }
}
