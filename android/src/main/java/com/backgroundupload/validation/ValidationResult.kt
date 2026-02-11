package com.backgroundupload.validation

/**
 * Represents the result of a validation operation.
 *
 * This sealed class uses Kotlin's type system to ensure all validation
 * results are handled properly. It forces callers to handle both success
 * and failure cases.
 *
 * Usage:
 * ```
 * when (val result = validator.validate(input)) {
 *     is ValidationResult.Success -> {
 *         // Use result.data
 *     }
 *     is ValidationResult.Failure -> {
 *         // Handle result.errorCode and result.errorMessage
 *     }
 * }
 * ```
 */
sealed class ValidationResult<out T> {

    /**
     * Validation succeeded.
     *
     * @param data The validated and parsed data
     */
    data class Success<out T>(val data: T) : ValidationResult<T>()

    /**
     * Validation failed.
     *
     * @param errorCode Machine-readable error code (e.g., "MISSING_URL")
     * @param errorMessage Human-readable error message
     * @param field Optional field name that failed validation
     */
    data class Failure(
        val errorCode: String,
        val errorMessage: String,
        val field: String? = null
    ) : ValidationResult<Nothing>()

    // ═══════════════════════════════════════════════════════════
    // Convenience methods
    // ═══════════════════════════════════════════════════════════

    /**
     * Returns true if this is a Success result.
     */
    fun isSuccess(): Boolean = this is Success<*>

    /**
     * Returns true if this is a Failure result.
     */
    fun isFailure(): Boolean = this is Failure

    /**
     * Gets the data if successful, or null if failed.
     */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Failure -> null
    }

    /**
     * Gets the data if successful, or throws an exception if failed.
     */
    fun getOrThrow(): T = when (this) {
        is Success -> data
        is Failure -> throw ValidationException(errorCode, errorMessage, field)
    }

    /**
     * Maps the success value to a new type.
     * If this is a Failure, returns the failure unchanged.
     *
     * @param transform Function to transform the success value
     * @return New ValidationResult with transformed value or original failure
     */
    inline fun <R> map(transform: (T) -> R): ValidationResult<R> = when (this) {
        is Success -> Success(transform(data))
        is Failure -> this
    }

    /**
     * Flat maps the success value to a new ValidationResult.
     * If this is a Failure, returns the failure unchanged.
     *
     * @param transform Function to transform success value to new ValidationResult
     * @return Result of transformation or original failure
     */
    inline fun <R> flatMap(transform: (T) -> ValidationResult<R>): ValidationResult<R> = when (this) {
        is Success -> transform(data)
        is Failure -> this
    }

    /**
     * Executes the given block if this is a Success.
     *
     * @param block Block to execute with the success data
     * @return This ValidationResult for chaining
     */
    inline fun onSuccess(block: (T) -> Unit): ValidationResult<T> {
        if (this is Success) {
            block(data)
        }
        return this
    }

    /**
     * Executes the given block if this is a Failure.
     *
     * @param block Block to execute with error details
     * @return This ValidationResult for chaining
     */
    inline fun onFailure(block: (errorCode: String, errorMessage: String, field: String?) -> Unit): ValidationResult<T> {
        if (this is Failure) {
            block(errorCode, errorMessage, field)
        }
        return this
    }
}

/**
 * Custom exception for validation failures.
 *
 * @param errorCode Machine-readable error code
 * @param errorMessage Human-readable error message
 * @param field Optional field name that failed validation
 */
class ValidationException(
    val errorCode: String,
    errorMessage: String,
    val field: String? = null
) : Exception(errorMessage) {

    override fun toString(): String {
        val fieldInfo = field?.let { " (field: $it)" } ?: ""
        return "ValidationException[$errorCode]: $message$fieldInfo"
    }
}
