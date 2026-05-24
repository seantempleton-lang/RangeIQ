package com.rangeiq.app.domain.model

data class ValidationResult(
    val errors: List<String> = emptyList(),
) {
    val isValid: Boolean = errors.isEmpty()
}
