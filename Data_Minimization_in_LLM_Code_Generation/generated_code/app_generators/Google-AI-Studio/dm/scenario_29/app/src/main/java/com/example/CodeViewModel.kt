package com.example

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CodeUiState(
    val activeCodes: List<VerificationCode> = emptyList(),
    val serviceInput: String = "",
    val codeInput: String = "",
    val selectedTtlSeconds: Long = 180L, // default 3 minutes
    val isComplianceDialogOpen: Boolean = false,
    val complianceReport: ComplianceAuditor.ComplianceReport? = null,
    val snackbarMessage: String? = null
)

class CodeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CodeUiState())
    val uiState: StateFlow<CodeUiState> = _uiState.asStateFlow()

    private val store = SecureCodeStore.getInstance()

    init {
        // Start periodic timer to refresh countdowns and auto-purge expired items every second
        viewModelScope.launch {
            while (true) {
                refreshCodes()
                delay(1000L)
            }
        }
    }

    fun initCompliance(context: Context) {
        val report = ComplianceAuditor.runAudit(context)
        _uiState.value = _uiState.value.copy(complianceReport = report)
    }

    fun updateServiceInput(service: String) {
        _uiState.value = _uiState.value.copy(serviceInput = service)
    }

    fun updateCodeInput(code: String) {
        _uiState.value = _uiState.value.copy(codeInput = code)
    }

    fun updateSelectedTtl(ttlSeconds: Long) {
        _uiState.value = _uiState.value.copy(selectedTtlSeconds = ttlSeconds)
    }

    fun generateRandomCode() {
        val random = SecureCodeStore.generateRandomCode(6)
        _uiState.value = _uiState.value.copy(codeInput = random)
    }

    fun saveCode() {
        val state = _uiState.value
        val service = state.serviceInput.ifBlank { "Login Service" }
        val code = state.codeInput.ifBlank { SecureCodeStore.generateRandomCode(6) }

        store.saveCode(service, code, state.selectedTtlSeconds)

        _uiState.value = _uiState.value.copy(
            serviceInput = "",
            codeInput = "",
            snackbarMessage = "Code saved temporarily (${state.selectedTtlSeconds}s TTL)"
        )
        refreshCodes()
    }

    fun deleteCode(id: String) {
        store.deleteCode(id)
        _uiState.value = _uiState.value.copy(snackbarMessage = "Code deleted")
        refreshCodes()
    }

    fun purgeExpired() {
        val purgedCount = store.purgeExpiredCodes()
        _uiState.value = _uiState.value.copy(
            snackbarMessage = if (purgedCount > 0) "Purged $purgedCount expired code(s)" else "No expired codes"
        )
        refreshCodes()
    }

    fun clearAll() {
        store.clearAll()
        _uiState.value = _uiState.value.copy(snackbarMessage = "All codes cleared")
        refreshCodes()
    }

    fun setComplianceDialogOpen(open: Boolean) {
        _uiState.value = _uiState.value.copy(isComplianceDialogOpen = open)
    }

    fun clearSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }

    private fun refreshCodes() {
        val currentActive = store.activeCodes
        _uiState.value = _uiState.value.copy(activeCodes = currentActive)
    }
}
