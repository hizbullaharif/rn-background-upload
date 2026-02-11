package com.backgroundupload.observers

/**
 * Defines all possible upload events.
 *
 * This is like a "menu" of events that can happen during an upload.
 *
 * Sealed class = Only these 4 event types can exist:
 *   1. Progress (upload is ongoing)
 *   2. Completed (upload succeeded)
 *   3. Error (upload failed)
 *   4. Cancelled (user cancelled)
 *
 * Example timeline:
 * Progress(0%) → Progress(25%) → Progress(50%) → Progress(75%) → Completed ✓
 *                                                              OR
 *                                                              Error ✗
 *                                                              OR
 *                                                              Cancelled ⛔
 */
sealed class UploadEvent {

  /**
   * Upload is making progress.
   *
   * This event fires multiple times as the upload progresses.
   *
   * Example:
   * UploadEvent.Progress(
   *   uploadId = "upload_123",
   *   progress = 45,              // 45%
   *   uploadedBytes = 4718592,    // ~4.5 MB
   *   totalBytes = 10485760       // 10 MB
   * )
   */
  data class Progress(
    val uploadId: String,        // Unique ID like "upload_123"
    val progress: Int,           // Percentage (0-100)
    val uploadedBytes: Long,     // Bytes uploaded so far
    val totalBytes: Long         // Total bytes to upload
  ) : UploadEvent() {

    /**
     * Converts this event to a Map for JavaScript.
     * JavaScript will receive this exact structure.
     */
    fun toMap(): Map<String, Any> = mapOf(
      "id" to uploadId,
      "progress" to progress,
      "uploadedBytes" to uploadedBytes.toString(), // String for large numbers
      "totalBytes" to totalBytes.toString()
    )
  }

  /**
   * Upload completed successfully.
   *
   * This event fires once when the server responds with success.
   *
   * Example:
   * UploadEvent.Completed(
   *   uploadId = "upload_123",
   *   responseCode = 200,                    // HTTP 200 OK
   *   responseBody = "{\"fileId\":\"abc\"}"  // Server response
   * )
   */
  data class Completed(
    val uploadId: String,        // Unique ID like "upload_123"
    val responseCode: Int,       // HTTP status code (200, 201, etc.)
    val responseBody: String     // Server response text
  ) : UploadEvent() {

    /**
     * Converts this event to a Map for JavaScript.
     */
    fun toMap(): Map<String, Any> = mapOf(
      "id" to uploadId,
      "responseCode" to responseCode,
      "responseBody" to responseBody
    )
  }

  /**
   * Upload failed with an error.
   *
   * This event fires when something goes wrong.
   *
   * Example:
   * UploadEvent.Error(
   *   uploadId = "upload_123",
   *   error = "Network connection lost",
   *   errorCode = "NETWORK_ERROR"
   * )
   */
  data class Error(
    val uploadId: String,        // Unique ID like "upload_123"
    val error: String,           // Human-readable error message
    val errorCode: String? = null // Machine-readable error code
  ) : UploadEvent() {

    /**
     * Converts this event to a Map for JavaScript.
     */
    fun toMap(): Map<String, Any> = buildMap {
      put("id", uploadId)
      put("error", error)
      errorCode?.let { put("errorCode", it) }
    }
  }

  /**
   * Upload was cancelled by the user.
   *
   * This event fires when the user calls cancelUpload().
   *
   * Example:
   * UploadEvent.Cancelled(
   *   uploadId = "upload_123"
   * )
   */
  data class Cancelled(
    val uploadId: String         // Unique ID like "upload_123"
  ) : UploadEvent() {

    /**
     * Converts this event to a Map for JavaScript.
     */
    fun toMap(): Map<String, Any> = mapOf(
      "id" to uploadId
    )
  }
}
