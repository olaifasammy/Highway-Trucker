package com.example.ui.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CompanyRepository
import com.example.data.DataStoreCompanyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class WelcomeViewModel(
    private val repository: CompanyRepository,
    private val onResetAllState: (suspend () -> Unit)? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WelcomeUiState())
    val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.activeCompany.collect { company ->
                _uiState.update { state ->
                    state.copy(activeCompany = company)
                }
            }
        }
    }

    fun onToggleCreateCompany() {
        _uiState.update { state ->
            val nextExpanded = !state.isCreateFormExpanded
            state.copy(
                isCreateFormExpanded = nextExpanded,
                inputError = null,
            )
        }
    }

    fun onOpenCreateForRename() {
        _uiState.update { state ->
            state.copy(
                showHeadquartersSheet = false,
                isCreateFormExpanded = true,
                companyNameInput = "",
                inputError = null,
            )
        }
    }

    fun onCompanyNameChanged(newValue: String) {
        if (newValue.length > MAX_COMPANY_NAME_LENGTH) return
        _uiState.update { state ->
            state.copy(
                companyNameInput = newValue,
                inputError = null,
            )
        }
    }

    fun onClearInput() {
        _uiState.update { state ->
            state.copy(
                companyNameInput = "",
                inputError = null,
            )
        }
    }

    fun onSubmitCompany(onCreated: (com.example.data.CompanyProfile) -> Unit = {}) {
        val currentState = _uiState.value
        if (currentState.isSubmitting) return

        val normalized = DataStoreCompanyRepository.normalizeCompanyName(currentState.companyNameInput)
        val validationError = when {
            normalized.isEmpty() -> CompanyNameError.EMPTY
            normalized.length < MIN_COMPANY_NAME_LENGTH -> CompanyNameError.TOO_SHORT
            else -> null
        }

        if (validationError != null) {
            _uiState.update { it.copy(inputError = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, inputError = null) }
            onResetAllState?.invoke()
            val created = repository.createCompany(normalized)
            _uiState.update {
                it.copy(
                    activeCompany = created,
                    isCreateFormExpanded = false,
                    companyNameInput = "",
                    isSubmitting = false,
                    justCreatedCompanyName = created.name,
                )
            }
            onCreated(created)
        }
    }

    fun onOpenHeadquarters() {
        if (_uiState.value.activeCompany != null) {
            _uiState.update { it.copy(showHeadquartersSheet = true) }
        }
    }

    fun onDismissHeadquarters() {
        _uiState.update { it.copy(showHeadquartersSheet = false) }
    }

    fun onDismissCreatedNotice() {
        _uiState.update { it.copy(justCreatedCompanyName = null) }
    }

    companion object {
        const val MIN_COMPANY_NAME_LENGTH = 2
        const val MAX_COMPANY_NAME_LENGTH = 28

        fun provideFactory(
            repository: CompanyRepository,
            onResetAllState: (suspend () -> Unit)? = null,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return WelcomeViewModel(repository, onResetAllState) as T
                }
            }
    }
}
