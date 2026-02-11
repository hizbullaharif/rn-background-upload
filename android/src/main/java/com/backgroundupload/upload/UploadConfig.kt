package com.backgroundupload.upload

/**
 * Configuration data for an upload request.
 *
 * This is the parsed, validated upload configuration that contains
 * all the information needed to create and execute an upload.
 *
 * Created by UploadConfigParser from JavaScript options.
 */
data class UploadConfig(
  /**
   * Upload endpoint URL.
   * Example: "https://api.example.com/upload"
   */
  val url: String,

  /**
   * Absolute path to the file to upload.
   * Example: "/storage/emulated/0/Download/video.mp4"
   */
  val filePath: String,

  /**
   * HTTP method to use for the upload.
   * Either "POST" or "PUT".
   * Default: "POST"
   */
  val method: String = "POST",

  /**
   * Upload type: "raw" or "multipart".
   * - "raw": Binary upload (file sent as request body)
   * - "multipart": Multipart form upload (file sent as form field)
   * Default: "raw"
   */
  val type: String = "raw",

  /**
   * Field name for multipart uploads.
   * Required when type = "multipart".
   * Example: "file", "video", "attachment"
   */
  val field: String? = null,

  /**
   * Maximum number of retry attempts on failure.
   * Default: 2
   */
  val maxRetries: Int = 2,

  /**
   * Custom upload ID (optional).
   * If not provided, the upload service will generate one automatically.
   */
  val customUploadId: String? = null,

  /**
   * HTTP headers to include in the upload request.
   * Example: {"Authorization": "Bearer token123", "Content-Type": "video/mp4"}
   */
  val headers: Map<String, String> = emptyMap(),

  /**
   * Form parameters for multipart uploads.
   * Only used when type = "multipart".
   * Example: {"userId": "123", "category": "videos"}
   */
  val parameters: Map<String, String> = emptyMap()
) {
  /**
   * Validates that the configuration is correct.
   * Throws IllegalStateException if validation fails.
   */
  fun validate() {
    require(url.isNotBlank()) { "URL cannot be blank" }
    require(filePath.isNotBlank()) { "File path cannot be blank" }
    require(method == "POST" || method == "PUT") { "Method must be POST or PUT" }
    require(type == "raw" || type == "multipart") { "Type must be 'raw' or 'multipart'" }

    if (type == "multipart") {
      require(!field.isNullOrBlank()) { "Field is required for multipart uploads" }
    }

    if (type == "raw" && parameters.isNotEmpty()) {
      throw IllegalStateException("Parameters are only supported for multipart uploads")
    }
  }

  /**
   * Returns true if this is a multipart upload.
   */
  fun isMultipart(): Boolean = type == "multipart"

  /**
   * Returns true if this is a binary/raw upload.
   */
  fun isBinary(): Boolean = type == "raw"
}
