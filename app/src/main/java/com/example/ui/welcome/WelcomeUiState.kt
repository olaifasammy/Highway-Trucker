package com.example.ui.welcome

import com.example.data.CompanyProfile

enum class CompanyNameError {
    EMPTY,
    TOO_SHORT,
}

data class WelcomeUiState(
    val activeCompany: CompanyProfile? = null,
    val isCreateFormExpanded: Boolean = false,
    val companyNameInput: String = "",
    val inputError: CompanyNameError? = null,
    val isSubmitting: Boolean = false,
    val showHeadquartersSheet: Boolean = false,
    val justCreatedCompanyName: String? = null,
)
