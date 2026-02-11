package com.backgroundupload.validation

import com.backgroundupload.utils.Constants
import com.backgroundupload.utils.Logger
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.ReadableType
import com.facebook.react.bridge.WritableNativeMap

/**
 * Validates input options for upload operations.
 *
 * This class centralizes all validation logic, making it easy to:
 * - Maintain consistent validation rules
 * - Update validation in one place
 * - Test validation logic independently
 * - Reuse validation across different entry points
 */
object InputValidator {

    /**
     * Validates upload options received from JavaScript.
     *
     * Checks:
     * - Required fields (url, path)
     * - Field types
     * - Field values (non-empty, valid format)
     * - Optional field types if present
     *
     * @param options The options map from JavaScript
     * @return ValidationResult.Success with options or ValidationResult.Failure with error
     */
    fun validateUploadOptions(options: ReadableMap?): ValidationResult<ReadableMap> {
        Logger.entering("validateUploadOptions")
    
        // Check if options exist
        if (options == null) {
            Logger.validationFailure("options", "Options map is null")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_OPTIONS,
                errorMessage = "Upload options cannot be null",
                field = "options"
            )
        }
    
        // Validate required fields and get cleaned values
        val cleanedPath = when (val result = validatePath(options)) {
            is ValidationResult.Success -> result.data
            is ValidationResult.Failure -> return result
        }
    
        validateUrl(options).let { result ->
            if (result is ValidationResult.Failure) return result
        }
    
        // Validate optional fields if present
        validateHeaders(options).let { result ->
            if (result is ValidationResult.Failure) return result
        }
    
        validateNotification(options).let { result ->
            if (result is ValidationResult.Failure) return result
        }
    
        validateParameters(options).let { result ->
            if (result is ValidationResult.Failure) return result
        }
    
        validateType(options).let { result ->
            if (result is ValidationResult.Failure) return result
        }
    
        // Create a new map with the cleaned path
        val cleanedOptions = WritableNativeMap()
        
        // Copy all fields from original options
        val iterator = options.keySetIterator()
        while (iterator.hasNextKey()) {
            val key = iterator.nextKey()
            when (options.getType(key)) {
                ReadableType.Null -> cleanedOptions.putNull(key)
                ReadableType.Boolean -> cleanedOptions.putBoolean(key, options.getBoolean(key))
                ReadableType.Number -> cleanedOptions.putDouble(key, options.getDouble(key))
                ReadableType.String -> cleanedOptions.putString(key, options.getString(key))
                ReadableType.Map -> cleanedOptions.putMap(key, options.getMap(key))
                ReadableType.Array -> cleanedOptions.putArray(key, options.getArray(key))
            }
        }
        
        // Override with cleaned path
        cleanedOptions.putString(Constants.Fields.PATH, cleanedPath)
    
        Logger.d("✓ All validations passed")
        Logger.exiting("validateUploadOptions", "Success")
    
        return ValidationResult.Success(cleanedOptions)
    }

    /**
     * Validates the 'url' field.
     *
     * Requirements:
     * - Must exist
     * - Must be a string
     * - Must not be empty or blank
     *
     * @param options Options map to validate
     * @return ValidationResult indicating success or failure
     */
    private fun validateUrl(options: ReadableMap): ValidationResult<String> {
        val fieldName = Constants.Fields.URL

        // Check if field exists
        if (!options.hasKey(fieldName)) {
            Logger.validationFailure(fieldName, "Field is missing")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.MISSING_URL,
                errorMessage = "Missing required field '$fieldName'. Upload endpoint URL is required.",
                field = fieldName
            )
        }

        // Check if field is a string
        if (options.getType(fieldName) != ReadableType.String) {
            Logger.validationFailure(fieldName, "Wrong type: ${options.getType(fieldName)}")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_URL_TYPE,
                errorMessage = "Field '$fieldName' must be a string, got ${options.getType(fieldName)}",
                field = fieldName
            )
        }

        // Get and validate value
        val url = options.getString(fieldName)
        if (url.isNullOrBlank()) {
            Logger.validationFailure(fieldName, "Value is empty or blank")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_URL,
                errorMessage = "Upload URL cannot be empty",
                field = fieldName
            )
        }

        Logger.validationSuccess(fieldName, url)
        return ValidationResult.Success(url)
    }

    /**
     * Validates the 'path' field.
     *
     * Requirements:
     * - Must exist
     * - Must be a string
     * - Must not be empty or blank
     *
     * @param options Options map to validate
     * @return ValidationResult indicating success or failure
     */
    private fun validatePath(options: ReadableMap): ValidationResult<String> {
        val fieldName = Constants.Fields.PATH

        // Check if field exists
        if (!options.hasKey(fieldName)) {
            Logger.validationFailure(fieldName, "Field is missing")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.MISSING_PATH,
                errorMessage = "Missing required field '$fieldName'. File path is required.",
                field = fieldName
            )
        }

        // Check if field is a string
        if (options.getType(fieldName) != ReadableType.String) {
            Logger.validationFailure(fieldName, "Wrong type: ${options.getType(fieldName)}")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_PATH_TYPE,
                errorMessage = "Field '$fieldName' must be a string, got ${options.getType(fieldName)}",
                field = fieldName
            )
        }

        // Get and validate value
        val path = options.getString(fieldName)
        if (path.isNullOrBlank()) {
            Logger.validationFailure(fieldName, "Value is empty or blank")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_PATH,
                errorMessage = "File path cannot be empty",
                field = fieldName
            )
        }

        Logger.validationSuccess(fieldName, path)
        return ValidationResult.Success(path)
    }

    /**
     * Validates the 'headers' field if present.
     *
     * Requirements:
     * - If present, must be a map/object
     *
     * @param options Options map to validate
     * @return ValidationResult indicating success or failure
     */
    private fun validateHeaders(options: ReadableMap): ValidationResult<Unit> {
        val fieldName = Constants.Fields.HEADERS

        if (!options.hasKey(fieldName)) {
            return ValidationResult.Success(Unit)
        }

        if (options.getType(fieldName) != ReadableType.Map) {
            Logger.validationFailure(fieldName, "Wrong type: ${options.getType(fieldName)}")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_HEADERS_TYPE,
                errorMessage = "Field '$fieldName' must be an object/map, got ${options.getType(fieldName)}",
                field = fieldName
            )
        }

        Logger.validationSuccess(fieldName, "Map")
        return ValidationResult.Success(Unit)
    }

    /**
     * Validates the 'notification' field if present.
     *
     * Requirements:
     * - If present, must be a map/object
     *
     * @param options Options map to validate
     * @return ValidationResult indicating success or failure
     */
    private fun validateNotification(options: ReadableMap): ValidationResult<Unit> {
        val fieldName = Constants.Fields.NOTIFICATION

        if (!options.hasKey(fieldName)) {
            return ValidationResult.Success(Unit)
        }

        if (options.getType(fieldName) != ReadableType.Map) {
            Logger.validationFailure(fieldName, "Wrong type: ${options.getType(fieldName)}")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_NOTIFICATION_TYPE,
                errorMessage = "Field '$fieldName' must be an object/map, got ${options.getType(fieldName)}",
                field = fieldName
            )
        }

        Logger.validationSuccess(fieldName, "Map")
        return ValidationResult.Success(Unit)
    }

    /**
     * Validates the 'parameters' field if present.
     *
     * Requirements:
     * - If present, must be a map/object
     *
     * @param options Options map to validate
     * @return ValidationResult indicating success or failure
     */
    private fun validateParameters(options: ReadableMap): ValidationResult<Unit> {
        val fieldName = Constants.Fields.PARAMETERS

        if (!options.hasKey(fieldName)) {
            return ValidationResult.Success(Unit)
        }

        if (options.getType(fieldName) != ReadableType.Map) {
            Logger.validationFailure(fieldName, "Wrong type: ${options.getType(fieldName)}")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_PARAMETERS_TYPE,
                errorMessage = "Field '$fieldName' must be an object/map, got ${options.getType(fieldName)}",
                field = fieldName
            )
        }

        Logger.validationSuccess(fieldName, "Map")
        return ValidationResult.Success(Unit)
    }

    /**
     * Validates the 'type' field if present.
     *
     * Requirements:
     * - If present, must be either "raw" or "multipart"
     *
     * @param options Options map to validate
     * @return ValidationResult indicating success or failure
     */
    private fun validateType(options: ReadableMap): ValidationResult<String> {
        val fieldName = Constants.Fields.TYPE

        if (!options.hasKey(fieldName)) {
            // Default to "raw" if not specified
            return ValidationResult.Success(Constants.DEFAULT_UPLOAD_TYPE)
        }

        if (options.getType(fieldName) != ReadableType.String) {
            Logger.validationFailure(fieldName, "Wrong type: ${options.getType(fieldName)}")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_TYPE,
                errorMessage = "Field '$fieldName' must be a string, got ${options.getType(fieldName)}",
                field = fieldName
            )
        }

        val type = options.getString(fieldName)
        if (type != Constants.UploadTypes.RAW && type != Constants.UploadTypes.MULTIPART) {
            Logger.validationFailure(fieldName, "Invalid value: $type")
            return ValidationResult.Failure(
                errorCode = Constants.ErrorCodes.INVALID_TYPE,
                errorMessage = "Field '$fieldName' must be '${Constants.UploadTypes.RAW}' or '${Constants.UploadTypes.MULTIPART}', got '$type'",
                field = fieldName
            )
        }

        // If type is multipart, field parameter is required
        if (type == Constants.UploadTypes.MULTIPART) {
            if (!options.hasKey(Constants.Fields.FIELD)) {
                Logger.validationFailure(Constants.Fields.FIELD, "Required for multipart uploads")
                return ValidationResult.Failure(
                    errorCode = Constants.ErrorCodes.MISSING_FIELD,
                    errorMessage = "Field '${Constants.Fields.FIELD}' is required for multipart uploads",
                    field = Constants.Fields.FIELD
                )
            }

            if (options.getType(Constants.Fields.FIELD) != ReadableType.String) {
                Logger.validationFailure(Constants.Fields.FIELD, "Wrong type")
                return ValidationResult.Failure(
                    errorCode = Constants.ErrorCodes.INVALID_TYPE,
                    errorMessage = "Field '${Constants.Fields.FIELD}' must be a string",
                    field = Constants.Fields.FIELD
                )
            }
        }

        Logger.validationSuccess(fieldName, type)
        return ValidationResult.Success(type)
    }
}
