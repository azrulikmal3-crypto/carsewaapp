package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgreementRepository
import com.example.data.AgreementStatus
import com.example.data.RentalAgreement
import com.example.data.VehicleCategory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class StatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    RETURNED("Returned"),
    VOID("Void")
}

data class LedgerSummary(
    val activeCount: Int = 0,
    val returnedCount: Int = 0,
    val activeDepositTotalRm: Double = 0.0,
    val totalRevenueRm: Double = 0.0
)

class AgreementsViewModel(
    private val repository: AgreementRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow(StatusFilter.ALL)
    val statusFilter: StateFlow<StatusFilter> = _statusFilter.asStateFlow()

    private val _categoryFilter = MutableStateFlow<VehicleCategory?>(null)
    val categoryFilter: StateFlow<VehicleCategory?> = _categoryFilter.asStateFlow()

    private val _mutationBusy = MutableStateFlow(false)
    val mutationBusy: StateFlow<Boolean> = _mutationBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val agreementsState: StateFlow<UiState<List<RentalAgreement>>> =
        repository.observeAgreements(currentUserId)
            .map<List<RentalAgreement>, UiState<List<RentalAgreement>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing agreements", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load agreements"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val filteredAgreementsState: StateFlow<UiState<List<RentalAgreement>>> = combine(
        agreementsState,
        _searchQuery,
        _statusFilter,
        _categoryFilter
    ) { state, query, status, category ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val trimmed = query.trim().lowercase()
                val filtered = state.data.filter { item ->
                    val matchesStatus = when (status) {
                        StatusFilter.ALL -> true
                        StatusFilter.ACTIVE -> item.statusEnum() == AgreementStatus.ACTIVE
                        StatusFilter.RETURNED -> item.statusEnum() == AgreementStatus.RETURNED
                        StatusFilter.VOID -> item.statusEnum() == AgreementStatus.VOID
                    }
                    val matchesCategory = category == null || item.categoryEnum() == category
                    val matchesQuery = trimmed.isEmpty() ||
                        item.serialNumber.lowercase().contains(trimmed) ||
                        item.hirerName.lowercase().contains(trimmed) ||
                        item.registrationNo.lowercase().contains(trimmed) ||
                        item.icOrPassportNo.lowercase().contains(trimmed) ||
                        item.telephoneNo.lowercase().contains(trimmed) ||
                        item.vehicleModel.lowercase().contains(trimmed)
                    matchesStatus && matchesCategory && matchesQuery
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val summaryState: StateFlow<LedgerSummary> = agreementsState.map { state ->
        if (state is UiState.Success) {
            val items = state.data
            val active = items.filter { it.statusEnum() == AgreementStatus.ACTIVE }
            val returned = items.filter { it.statusEnum() == AgreementStatus.RETURNED }
            LedgerSummary(
                activeCount = active.size,
                returnedCount = returned.size,
                activeDepositTotalRm = active.sumOf { it.depositRm },
                totalRevenueRm = items.filter { it.statusEnum() != AgreementStatus.VOID }.sumOf { it.totalRm }
            )
        } else {
            LedgerSummary()
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LedgerSummary()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateStatusFilter(filter: StatusFilter) {
        _statusFilter.value = filter
    }

    fun updateCategoryFilter(category: VehicleCategory?) {
        _categoryFilter.value = category
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun suggestNextSerialNumber(): String {
        val current = (agreementsState.value as? UiState.Success)?.data.orEmpty()
        val maxSerial = current.mapNotNull { it.serialNumber.filter(Char::isDigit).toIntOrNull() }.maxOrNull()
        return if (maxSerial != null && maxSerial >= 23986) {
            (maxSerial + 1).toString()
        } else {
            "23986"
        }
    }

    fun findAgreement(agreementId: String): RentalAgreement? {
        return (agreementsState.value as? UiState.Success)?.data?.firstOrNull { it.id == agreementId }
    }

    fun saveAgreement(
        existingId: String?,
        agreement: RentalAgreement,
        onSaved: (String) -> Unit
    ) {
        if (_mutationBusy.value) return
        viewModelScope.launch {
            _mutationBusy.value = true
            val result = if (existingId.isNullOrBlank()) {
                repository.createAgreement(agreement)
            } else {
                repository.updateAgreement(agreement.copy(id = existingId))
                    .map { existingId }
            }
            _mutationBusy.value = false
            result.fold(
                onSuccess = { savedId ->
                    _actionMessage.value = "Memorandum #${agreement.serialNumber} saved"
                    onSaved(savedId)
                },
                onFailure = { error ->
                    _actionMessage.value = error.localizedMessage ?: "Failed to save memorandum"
                }
            )
        }
    }

    fun completeReturn(
        agreement: RentalAgreement,
        returnDate: String,
        returnTime: String,
        days: Long,
        lateHours: Long,
        lateFeeRm: Double,
        totalRm: Double,
        notes: String,
        onCompleted: () -> Unit
    ) {
        if (_mutationBusy.value) return
        viewModelScope.launch {
            _mutationBusy.value = true
            val result = repository.completeReturn(
                agreementId = agreement.id,
                returnDate = returnDate,
                returnTime = returnTime,
                days = days,
                lateHours = lateHours,
                lateFeeRm = lateFeeRm,
                totalRm = totalRm,
                notes = notes,
                hirerSignature = agreement.hirerSignature,
                authorisedSignature = agreement.authorisedSignature,
                authorisedName = agreement.authorisedName
            )
            _mutationBusy.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Memo #${agreement.serialNumber} marked as Returned"
                    onCompleted()
                },
                onFailure = { error ->
                    _actionMessage.value = error.localizedMessage ?: "Failed to complete return"
                }
            )
        }
    }

    fun voidAgreement(
        agreement: RentalAgreement,
        reasonNote: String,
        onVoided: () -> Unit
    ) {
        if (_mutationBusy.value) return
        viewModelScope.launch {
            _mutationBusy.value = true
            val combinedNotes = if (reasonNote.isBlank()) agreement.notes else "[VOID] $reasonNote\n${agreement.notes}".trim()
            val result = repository.voidAgreement(agreement.id, combinedNotes)
            _mutationBusy.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Memo #${agreement.serialNumber} voided"
                    onVoided()
                },
                onFailure = { error ->
                    _actionMessage.value = error.localizedMessage ?: "Failed to void memorandum"
                }
            )
        }
    }

    fun deleteAgreement(
        agreementId: String,
        serialNumber: String,
        onDeleted: () -> Unit
    ) {
        if (_mutationBusy.value) return
        viewModelScope.launch {
            _mutationBusy.value = true
            val result = repository.deleteAgreement(agreementId)
            _mutationBusy.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "Memo #$serialNumber deleted"
                    onDeleted()
                },
                onFailure = { error ->
                    _actionMessage.value = error.localizedMessage ?: "Failed to delete memorandum"
                }
            )
        }
    }

    private companion object {
        const val TAG = "AgreementsVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
