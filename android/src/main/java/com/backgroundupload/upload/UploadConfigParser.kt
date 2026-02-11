package com.backgroundupload.upload

import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.ReadableType
import com.backgroundupload.validation.ValidationResult
import com.backgroundupload.utils.Constants
import com.backgroundupload.utils.Logger

/**
 * Parses upload configuration from JavaScript options.
 *
 * Converts ReadableMap from React Native into a type-safe UploadConfig object.
 */
object UploadConfigParser {

  /**
   * Parses upload configuration from JavaScript options.
   *
   * @param options Validated ReadableMap from JavaScript
   * @return ValidationResult with UploadConfig or error
   *
   * Expected options structure:
   * {
   *   url: string,              // Required
   *   path: string,             // Required
   *   method?: "POST" | "PUT",  // Optional, default "POST"
   *   type?: "raw" | "multipart", // Optional, default "raw"
   *   field?: string,           // Required if type="multipart"
   *   maxRetries?: number,      // Optional, default 2
   *   customUploadId?: string,  // Optional
   *   headers?: object,         // Optional
   *   parameters?: object       // Optional (multipart only)
   * }
   */
  fun parseUploadConfig(options: ReadableMap): ValidationResult<UploadConfig> {
    Logger.entering("parseUploadConfig")

    try {
      // ═══════════════════════════════════════════════════════════
      // EXTRACT REQUIRED FIELDS
      // ═══════════════════════════════════════════════════════════

      val url = options.getString("url")
        ?: return ValidationResult.Failure(
          Constants.ErrorCodes.INVALID_INPUT,
          "URL is required"
        )

      val filePath = options.getString("path")
        ?: return ValidationResult.Failure(
          Constants.ErrorCodes.INVALID_INPUT,
          "File path is required"
        )

      // ═══════════════════════════════════════════════════════════
      // EXTRACT OPTIONAL FIELDS WITH DEFAULTS
      // ═══════════════════════════════════════════════════════════

      val method = if (options.hasKey("method") && options.getType("method") == ReadableType.String) {
        options.getString("method")?.uppercase() ?: "POST"
      } else {
        "POST"
      }

      val type = if (options.hasKey("type") && options.getType("type") == ReadableType.String) {
        options.getString("type") ?: "raw"
      } else {
        "raw"
      }

      val maxRetries = if (options.hasKey("maxRetries") && options.getType("maxRetries") == ReadableType.Number) {
        options.getInt("maxRetries")
      } else {
        2
      }

      val customUploadId = if (options.hasKey("customUploadId") && options.getType("customUploadId") == ReadableType.String) {
        options.getString("customUploadId")
      } else {
        null
      }

      // ═══════════════════════════════════════════════════════════
      // EXTRACT FIELD (for multipart)
      // ═══════════════════════════════════════════════════════════

      val field = if (options.hasKey("field") && options.getType("field") == ReadableType.String) {
        options.getString("field")
      } else {
        null
      }

      // ═══════════════════════════════════════════════════════════
      // EXTRACT HEADERS
      // ═══════════════════════════════════════════════════════════

      val headers = if (options.hasKey("headers") && options.getType("headers") == ReadableType.Map) {
        parseStringMap(options.getMap("headers")!!, "headers")
      } else {
        emptyMap()
      }

      // ═══════════════════════════════════════════════════════════
      // EXTRACT PARAMETERS (for multipart)
      // ═══════════════════════════════════════════════════════════

      val parameters = if (options.hasKey("parameters") && options.getType("parameters") == ReadableType.Map) {
        parseStringMap(options.getMap("parameters")!!, "parameters")
      } else {
        emptyMap()
      }

      // ═══════════════════════════════════════════════════════════
      // CREATE CONFIG OBJECT
      // ═══════════════════════════════════════════════════════════

      val config = UploadConfig(
        url = url,
        filePath = filePath,
        method = method,
        type = type,
        field = field,
        maxRetries = maxRetries,
        customUploadId = customUploadId,
        headers = headers,
        parameters = parameters
      )

      // ═══════════════════════════════════════════════════════════
      // VALIDATE CONFIG
      // ═══════════════════════════════════════════════════════════

      try {
        config.validate()
      } catch (e: IllegalArgumentException) {
        Logger.w("Upload config validation failed: ${e.message}")
        return ValidationResult.Failure(
          Constants.ErrorCodes.INVALID_INPUT,
          e.message ?: "Invalid upload configuration"
        )
      } catch (e: IllegalStateException) {
        Logger.w("Upload config validation failed: ${e.message}")
        return ValidationResult.Failure(
          Constants.ErrorCodes.INVALID_INPUT,
          e.message ?: "Invalid upload configuration"
        )
      }

      Logger.exiting("parseUploadConfig", "success" to true)
      return ValidationResult.Success(config)

    } catch (e: Exception) {
      Logger.e("Failed to parse upload config", e)
      return ValidationResult.Failure(
        Constants.ErrorCodes.INVALID_INPUT,
        "Failed to parse upload configuration: ${e.message}"
      )
    }
  }

  /**
   * Parses a ReadableMap into a Map<String, String>.
   * Validates that all values are strings.
   *
   * @param readableMap The map to parse
   * @param fieldName Name of the field (for error messages)
   * @return Map of string key-value pairs
   */
  private fun parseStringMap(readableMap: ReadableMap, fieldName: String): Map<String, String> {
    val result = mutableMapOf<String, String>()
    val iterator = readableMap.keySetIterator()

    while (iterator.hasNextKey()) {
      val key = iterator.nextKey()

      if (readableMap.getType(key) != ReadableType.String) {
        Logger.w("$fieldName contains non-string value for key '$key', skipping")
        continue
      }

      val value = readableMap.getString(key)
      if (value != null) {
        result[key] = value
      }
    }

    return result
  }
}
