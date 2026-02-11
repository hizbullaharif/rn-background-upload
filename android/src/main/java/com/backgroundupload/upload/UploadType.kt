package com.backgroundupload.upload

import com.backgroundupload.utils.Constants

/**
 * Enum representing the type of upload to perform.
 *
 * Visual comparison:
 *
 * RAW (Binary):
 * ┌────────────────────────────────┐
 * │ POST /upload                   │
 * │ Content-Type: video/mp4        │
 * │                                │
 * │ [Raw file bytes...]            │
 * └────────────────────────────────┘
 *
 * MULTIPART (Form Data):
 * ┌────────────────────────────────┐
 * │ POST /upload                   │
 * │ Content-Type: multipart/form.. │
 * │                                │
 * │ --boundary                     │
 * │ name="userId"                  │
 * │ 123                            │
 * │ --boundary                     │
 * │ name="file"; filename="..."    │
 * │ [File bytes...]                │
 * │ --boundary--                   │
 * └────────────────────────────────┘
 */
enum class UploadType(val value: String) {
  /**
   * Raw binary upload.
   *
   * Characteristics:
   * - Uploads file as-is in request body
   * - No form fields or parameters
   * - Simpler, faster for single file uploads
   * - Content-Type is the file's MIME type
   *
   * Use when:
   * - Uploading a single file
   * - No additional metadata needed
   * - Server expects raw file bytes
   */
  RAW(Constants.UploadTypes.RAW),

  /**
   * Multipart form data upload.
   *
   * Characteristics:
   * - Uses multipart/form-data encoding
   * - Can include form fields and parameters
   * - Can upload multiple files (if needed)
   * - Adds encoding overhead
   *
   * Use when:
   * - Need to send metadata with file
   * - Server expects form data
   * - Multiple form fields required
   */
  MULTIPART(Constants.UploadTypes.MULTIPART);

  companion object {
    /**
     * Parses upload type from string value.
     *
     * @param value String value ("raw" or "multipart")
     * @return Corresponding UploadType
     * @throws IllegalArgumentException if value is invalid
     */
    fun fromString(value: String): UploadType {
      return when (value.lowercase()) {
        Constants.UploadTypes.RAW -> RAW
        Constants.UploadTypes.MULTIPART -> MULTIPART
        else -> throw IllegalArgumentException(
          "Invalid upload type: '$value'. Must be '${Constants.UploadTypes.RAW}' or '${Constants.UploadTypes.MULTIPART}'"
        )
      }
    }

    /**
     * Safely parses upload type from string, returning null if invalid.
     *
     * @param value String value to parse
     * @return UploadType or null if invalid
     */
    fun fromStringOrNull(value: String?): UploadType? {
      return try {
        value?.let { fromString(it) }
      } catch (e: IllegalArgumentException) {
        null
      }
    }

    /**
     * Returns the default upload type.
     *
     * @return RAW as default
     */
    fun default(): UploadType = RAW
  }

  /**
   * Checks if this upload type requires a field name.
   *
   * @return true if field name is required (MULTIPART), false otherwise
   */
  fun requiresFieldName(): Boolean = this == MULTIPART

  /**
   * Checks if this upload type supports parameters.
   *
   * @return true if parameters are supported (MULTIPART), false otherwise
   */
  fun supportsParameters(): Boolean = this == MULTIPART

  /**
   * Returns a human-readable description of this upload type.
   */
  fun description(): String = when (this) {
    RAW -> "Raw binary upload (single file, no metadata)"
    MULTIPART -> "Multipart form data upload (supports metadata and parameters)"
  }
}
