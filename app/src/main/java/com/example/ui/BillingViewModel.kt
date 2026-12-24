package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GuardRepository
import com.example.data.remote.BillingRepository
import com.example.data.remote.PaymentMethod
import com.example.data.remote.PaymentRequestDoc
import com.example.data.remote.SubscriptionTier
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface BillingRequestsUiState {
    data object Loading : BillingRequestsUiState
    data class Ready(val requests: List<PaymentRequestDoc>) : BillingRequestsUiState
    data class Error(val message: String) : BillingRequestsUiState
}

class BillingViewModel(
    private val billingRepo: BillingRepository,
    private val localRepo: GuardRepository,
    currentUserId: String
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val requestsState: StateFlow<BillingRequestsUiState> = billingRepo
        .observeMyPaymentRequests(currentUserId)
        .map<List<PaymentRequestDoc>, BillingRequestsUiState> { BillingRequestsUiState.Ready(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(
                BillingRequestsUiState.Error(
                    (firestoreError ?: error).localizedMessage ?: "Could not load payment requests."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BillingRequestsUiState.Loading
        )

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun submitPaymentRequest(
        planTier: SubscriptionTier,
        amountBdt: Int,
        method: PaymentMethod,
        senderNumber: String,
        trxId: String,
        note: String,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val result = billingRepo.submitPaymentRequest(
                planTier = planTier,
                amountBdt = amountBdt,
                method = method,
                senderNumber = senderNumber,
                trxId = trxId,
                note = note
            )
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Payment verification submitted! Admin will activate your Pro plan shortly."
                onSubmitted()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Failed to submit payment request."
            }
        }
    }

    fun redeemLicenseCode(
        rawCode: String,
        onRedeemed: () -> Unit = {}
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            _isBusy.value = true
            val result = billingRepo.redeemLicenseCode(rawCode)
            result.onSuccess { (doc, expiresAtMillis) ->
                localRepo.applyCloudSubscriptionState(
                    isPremium = true,
                    tier = doc.tier,
                    expiresAtMillis = expiresAtMillis,
                    suspended = false,
                    activeLicenseCode = doc.code
                )
                _isBusy.value = false
                _statusMessage.value = "Pro unlocked (${doc.tier}) with license ${doc.code}!"
                onRedeemed()
            }.onFailure { err ->
                _isBusy.value = false
                _statusMessage.value = err.localizedMessage ?: "Could not activate license code."
            }
        }
    }
}
