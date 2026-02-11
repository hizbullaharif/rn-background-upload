package com.backgroundupload.observers

import com.backgroundupload.utils.Logger
import com.backgroundupload.BackgroundUploadModule
import com.facebook.react.bridge.Arguments
import com.facebook.react.bridge.WritableMap

/**
 * Sends upload events to JavaScript.
 *
 * This is the "messenger" that takes Kotlin events and delivers them
 * to your JavaScript code in React Native.
 *
 * Flow:
 * Kotlin Event → UploadEventEmitter → JavaScript EventEmitter
 *
 * Example:
 * UploadEvent.Progress → emitProgress() → module.sendProgressEvent() → JavaScript
 */
class UploadEventEmitter(
  private val module: BackgroundUploadModule
) {

  /**
   * Main entry point: emit any upload event.
   *
   * This figures out what type of event it is and calls the right method.
   *
   * Usage:
   *   val event = UploadEvent.Progress(...)
   *   eventEmitter.emit(event)
   */
  fun emit(event: UploadEvent) {
    try {
      when (event) {
        is UploadEvent.Progress -> emitProgress(event)
        is UploadEvent.Completed -> emitCompleted(event)
        is UploadEvent.Error -> emitError(event)
        is UploadEvent.Cancelled -> emitCancelled(event)
      }
    } catch (e: Exception) {
      Logger.e("Failed to emit upload event", e)
    }
  }

  /**
   * Emits a progress event.
   *
   * What happens:
   * 1. Logs the progress (for debugging)
   * 2. Converts event to JavaScript-friendly map
   * 3. Sends to JavaScript via module.sendProgressEvent()
   *
   * JavaScript receives:
   * {
   *   uploadId: "upload_123",
   *   progress: 45,
   *   uploadedBytes: "4718592",
   *   totalBytes: "10485760"
   * }
   */
  private fun emitProgress(event: UploadEvent.Progress) {
    // Log for debugging
    Logger.uploadProgress(
      event.uploadId,
      event.progress,
      event.uploadedBytes,
      event.totalBytes
    )

    // Convert to JavaScript format
    val params = mapToWritableMap(event.toMap())

    // Send to JavaScript using public wrapper method
    module.sendProgressEvent(params)
  }

  /**
   * Emits a completed event.
   *
   * JavaScript receives:
   * {
   *   id: "upload_123",
   *   responseCode: 200,
   *   responseBody: "{\"success\":true}"
   * }
   */
  private fun emitCompleted(event: UploadEvent.Completed) {
    Logger.uploadEvent(event.uploadId, "Upload completed successfully")
    Logger.d("Response code: ${event.responseCode}")
    Logger.d("Response body: ${event.responseBody.take(100)}...")

    val params = mapToWritableMap(event.toMap())
    module.sendCompletedEvent(params)
  }

  /**
   * Emits an error event.
   *
   * JavaScript receives:
   * {
   *   id: "upload_123",
   *   error: "Network connection lost",
   *   errorCode: "NETWORK_ERROR"
   * }
   */
  private fun emitError(event: UploadEvent.Error) {
    Logger.uploadEvent(event.uploadId, "Upload failed: ${event.error}")

    val params = mapToWritableMap(event.toMap())
    module.sendErrorEvent(params)
  }

  /**
   * Emits a cancelled event.
   *
   * JavaScript receives:
   * {
   *   id: "upload_123"
   * }
   */
  private fun emitCancelled(event: UploadEvent.Cancelled) {
    Logger.uploadEvent(event.uploadId, "Upload cancelled")

    val params = mapToWritableMap(event.toMap())
    module.sendCancelledEvent(params)
  }

  /**
   * Converts a Kotlin Map to React Native WritableMap.
   *
   * React Native needs a special type called WritableMap to send data
   * to JavaScript. This function does the conversion.
   *
   * Example:
   * mapOf("id" to "upload_123", "progress" to 45)
   *   ↓
   * WritableMap { "id": "upload_123", "progress": 45 }
   */
  private fun mapToWritableMap(map: Map<String, Any>): WritableMap {
    val writableMap = Arguments.createMap()

    for ((key, value) in map) {
      when (value) {
        is String -> writableMap.putString(key, value)
        is Int -> writableMap.putInt(key, value)
        is Double -> writableMap.putDouble(key, value)
        is Boolean -> writableMap.putBoolean(key, value)
        is Long -> writableMap.putString(key, value.toString())
        else -> Logger.w("Unsupported type for key '$key': ${value::class.simpleName}")
      }
    }

    return writableMap
  }
}
