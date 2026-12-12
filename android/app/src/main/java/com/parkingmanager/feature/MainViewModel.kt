package com.parkingmanager.feature

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.parkingmanager.core.common.HindiTtsManager
import com.parkingmanager.core.security.BackupRestoreManager
import com.parkingmanager.core.workers.ExpiryReconciliationWorker
import com.parkingmanager.domain.model.ActivityLog
import com.parkingmanager.domain.model.AppSettings
import com.parkingmanager.domain.model.ParkingRecord
import com.parkingmanager.domain.model.ParkingStatus
import com.parkingmanager.domain.model.Payment
import com.parkingmanager.domain.model.PaymentMethod
import com.parkingmanager.domain.model.VehicleType
import com.parkingmanager.domain.model.VehicleWithCurrentParking
import com.parkingmanager.domain.repository.ParkingRepository
import com.parkingmanager.domain.usecase.CreateParkingRecordUseCase
import com.parkingmanager.domain.usecase.NormalizeVehicleNumberUseCase
import com.parkingmanager.domain.usecase.ReconcileExpiredParkingUseCase
import com.parkingmanager.domain.usecase.RecordPaymentUseCase
import com.parkingmanager.domain.usecase.RenewParkingUseCase
import com.parkingmanager.licensing.entitlement.AppAccessState
import com.parkingmanager.licensing.repository.EntitlementManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: ParkingRepository,
    private val createParkingRecord: CreateParkingRecordUseCase,
    private val renewParking: RenewParkingUseCase,
    private val recordPayment: RecordPaymentUseCase,
    private val reconcileExpiredParking: ReconcileExpiredParkingUseCase,
    private val normalizeVehicleNumber: NormalizeVehicleNumberUseCase,
    private val entitlementManager: EntitlementManager,
    private val backupRestoreManager: BackupRestoreManager,
    private val ttsManager: HindiTtsManager
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _scannedPlate = MutableStateFlow("")
    val scannedPlate: StateFlow<String> = _scannedPlate.asStateFlow()

    private val _pendingOrderId = MutableStateFlow<String?>(null)
    val pendingOrderId: StateFlow<String?> = _pendingOrderId.asStateFlow()

    private val _availableUpdate = MutableStateFlow<com.parkingmanager.licensing.entitlement.AppVersionResponseDto?>(null)
    val availableUpdate: StateFlow<com.parkingmanager.licensing.entitlement.AppVersionResponseDto?> = _availableUpdate.asStateFlow()

    val accessState: StateFlow<AppAccessState> = entitlementManager.accessStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppAccessState.UNREGISTERED)

    val subscriptionEndDate: StateFlow<String?> = entitlementManager.subscriptionEndDateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<AppSettings> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val activeCount: StateFlow<Int> = repository.observeActiveCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val graceCount: StateFlow<Int> = repository.observeGraceCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val graceRecords: StateFlow<List<ParkingRecord>> = repository.observeByStatus(ParkingStatus.EXPIRED)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vehiclesWithParking: StateFlow<List<VehicleWithCurrentParking>> = _searchQuery
        .flatMapLatest { q -> repository.observeVehiclesWithParking(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<Payment>> = repository.observeAllPayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activityLogs: StateFlow<List<ActivityLog>> = repository.observeActivityLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            entitlementManager.recordCurrentClock()
            reconcileExpiredParking()
            _availableUpdate.value = entitlementManager.checkForAppUpdate(com.parkingmanager.BuildConfig.VERSION_CODE)
        }
    }

    fun dismissUpdateDialog() {
        _availableUpdate.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setScannedPlate(plate: String) {
        _scannedPlate.value = normalizeVehicleNumber(plate)
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun activateTrial() {
        viewModelScope.launch {
            entitlementManager.activateTrialOnline()
                .onSuccess {
                    _statusMessage.value = "7 दिन का मुफ्त ट्रायल शुरू हो गया है"
                    ttsManager.speak("7 दिन का मुफ्त ट्रायल शुरू हो गया है", settings.value.voiceEnabled)
                }
                .onFailure { e ->
                    _statusMessage.value = e.message ?: "ट्रायल शुरू करने में त्रुटि"
                }
        }
    }

    fun startSubscriptionPurchase(onOpenCheckoutUrl: (String) -> Unit) {
        viewModelScope.launch {
            entitlementManager.createSubscriptionOrder()
                .onSuccess { order ->
                    if (order.stubMode) {
                        verifyPendingSubscription(order.orderId)
                    } else {
                        _pendingOrderId.value = order.orderId
                        val url = "${com.parkingmanager.BuildConfig.LICENSING_BASE_URL}api/v1/payments/checkout?sessionId=${order.paymentSessionId}&env=${order.environment}"
                        onOpenCheckoutUrl(url)
                    }
                }
                .onFailure { e ->
                    _statusMessage.value = e.message ?: "ऑर्डर बनाने में त्रुटि"
                }
        }
    }

    fun verifyPendingSubscription(orderId: String? = _pendingOrderId.value) {
        val targetOrder = orderId ?: return
        viewModelScope.launch {
            entitlementManager.verifySubscriptionOrder(targetOrder)
                .onSuccess {
                    _pendingOrderId.value = null
                    _statusMessage.value = "30 दिन की सदस्यता सक्रिय हो गई है"
                    ttsManager.speak("30 दिन की सदस्यता सक्रिय हो गई है", settings.value.voiceEnabled)
                }
                .onFailure { e ->
                    _statusMessage.value = e.message ?: "भुगतान सत्यापित नहीं हो सका"
                }
        }
    }

    fun registerVehicleAndStartParking(
        rawNumber: String,
        vehicleType: VehicleType,
        monthlyFee: Long,
        markPaidNow: Boolean,
        paymentMethod: PaymentMethod,
        imagePath: String? = null
    ) {
        viewModelScope.launch {
            if (!entitlementManager.canWriteBusinessData()) {
                _statusMessage.value = "सदस्यता समाप्त है। कृपया नवीनीकरण करें।"
                return@launch
            }
            val normalized = normalizeVehicleNumber(rawNumber)
            val existing = repository.getVehicleByNumber(normalized)
            val vehicleResult = if (existing != null) {
                Result.success(existing)
            } else {
                repository.registerVehicle(normalized, vehicleType, imagePath)
            }

            vehicleResult.onSuccess { vehicle ->
                createParkingRecord(
                    vehicleId = vehicle.id,
                    startDate = LocalDate.now(),
                    monthlyAmount = monthlyFee,
                    markPaidNow = markPaidNow,
                    paymentMethod = paymentMethod
                ).onSuccess {
                    ExpiryReconciliationWorker.triggerImmediate(appContext)
                    _statusMessage.value = "${vehicle.vehicleNumber} की पार्किंग सहेजी गई"
                    ttsManager.speak("${vehicle.vehicleNumber} की पार्किंग सहेजी गई", settings.value.voiceEnabled)
                }.onFailure { e ->
                    _statusMessage.value = e.message
                }
            }.onFailure { e ->
                _statusMessage.value = e.message
            }
        }
    }

    fun renewParkingSubscription(
        parkingId: Long,
        amountPaid: Long,
        method: PaymentMethod
    ) {
        viewModelScope.launch {
            if (!entitlementManager.canWriteBusinessData()) {
                _statusMessage.value = "सदस्यता समाप्त है। कृपया नवीनीकरण करें।"
                return@launch
            }
            renewParking(parkingId, amountPaid, method)
                .onSuccess {
                    ExpiryReconciliationWorker.triggerImmediate(appContext)
                    _statusMessage.value = "पार्किंग नवीनीकरण सफल"
                    ttsManager.speak("पार्किंग नवीनीकरण सफल", settings.value.voiceEnabled)
                }
                .onFailure { e -> _statusMessage.value = e.message }
        }
    }

    fun recordCustomerPayment(
        parkingId: Long,
        amount: Long,
        method: PaymentMethod,
        notes: String?
    ) {
        viewModelScope.launch {
            if (!entitlementManager.canWriteBusinessData()) {
                _statusMessage.value = "सदस्यता समाप्त है। कृपया नवीनीकरण करें।"
                return@launch
            }
            recordPayment(parkingId, amount, method, notes = notes)
                .onSuccess {
                    _statusMessage.value = "₹$amount भुगतान दर्ज किया गया"
                    ttsManager.speak("$amount रुपये भुगतान दर्ज किया गया", settings.value.voiceEnabled)
                }
                .onFailure { e -> _statusMessage.value = e.message }
        }
    }

    fun updateVehicleNumber(vehicleId: Long, newRawNumber: String) {
        viewModelScope.launch {
            if (!entitlementManager.canWriteBusinessData()) {
                _statusMessage.value = "सदस्यता समाप्त है। कृपया नवीनीकरण करें।"
                return@launch
            }
            val normalized = normalizeVehicleNumber(newRawNumber)
            if (normalized.isBlank()) {
                _statusMessage.value = "गाड़ी नंबर खाली नहीं हो सकता"
                return@launch
            }
            val current = repository.getVehicleById(vehicleId) ?: return@launch
            val duplicate = repository.getVehicleByNumber(normalized)
            if (duplicate != null && duplicate.id != vehicleId) {
                _statusMessage.value = "$normalized पहले से पंजीकृत है"
                return@launch
            }
            repository.updateVehicle(current.copy(vehicleNumber = normalized))
                .onSuccess {
                    _statusMessage.value = "गाड़ी नंबर $normalized अपडेट हो गया"
                    ttsManager.speak("गाड़ी नंबर $normalized अपडेट हो गया", settings.value.voiceEnabled)
                }
                .onFailure { e -> _statusMessage.value = e.message }
        }
    }

    fun saveSettings(updated: AppSettings) {
        viewModelScope.launch {
            repository.updateSettings(updated)
            _statusMessage.value = "सेटिंग्स सहेजी गईं"
        }
    }

    fun exportBackup(destUri: Uri) {
        viewModelScope.launch {
            backupRestoreManager.exportEncryptedBackup(destUri)
                .onSuccess { _statusMessage.value = "बैकअप सफलतापूर्वक सहेजा गया" }
                .onFailure { e -> _statusMessage.value = e.message ?: "बैकअप विफल" }
        }
    }

    fun restoreBackup(sourceUri: Uri) {
        viewModelScope.launch {
            backupRestoreManager.restoreEncryptedBackup(sourceUri)
                .onSuccess {
                    reconcileExpiredParking()
                    _statusMessage.value = "बैकअप रीस्टोर हो गया"
                }
                .onFailure { e -> _statusMessage.value = e.message ?: "रीस्टोर विफल" }
        }
    }
}

