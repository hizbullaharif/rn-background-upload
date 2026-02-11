package com.backgroundupload.observers

import android.app.Application
import android.content.Context
import com.backgroundupload.utils.Logger
import com.backgroundupload.BackgroundUploadModule
import net.gotev.uploadservice.data.UploadInfo
import net.gotev.uploadservice.exceptions.UploadError
import net.gotev.uploadservice.exceptions.UserCancelledUploadException
import net.gotev.uploadservice.network.ServerResponse
import net.gotev.uploadservice.observer.request.GlobalRequestObserver
import net.gotev.uploadservice.observer.request.RequestObserverDelegate

/**
 * Watches upload events and creates UploadEvent objects.
 *
 * This is the "watcher" - it listens to the upload service and
 * converts native events into our UploadEvent format, then sends
 * them to JavaScript.
 *
 * How it works:
 * Upload Service fires onProgress()
 *   → UploadObserver receives it
 *   → Creates UploadEvent.Progress
 *   → Sends to UploadEventEmitter
 *   → Goes to JavaScript
 */
class UploadObserver(
  private val eventEmitter: UploadEventEmitter
) : RequestObserverDelegate {

  /**
   * Called repeatedly as the upload progresses.
   *
   * The upload service calls this with updated information each time
   * a chunk of data is uploaded.
   *
   * Example calls:
   * 1. onProgress(uploadedBytes=0, totalBytes=10MB)         → 0%
   * 2. onProgress(uploadedBytes=2.5MB, totalBytes=10MB)     → 25%
   * 3. onProgress(uploadedBytes=5MB, totalBytes=10MB)       → 50%
   * 4. onProgress(uploadedBytes=7.5MB, totalBytes=10MB)     → 75%
   * 5. onProgress(uploadedBytes=10MB, totalBytes=10MB)      → 100%
   */
  override fun onProgress(context: Context, uploadInfo: UploadInfo) {
    // Extract information
    val uploadId = uploadInfo.uploadId
    val uploadedBytes = uploadInfo.uploadedBytes
    val totalBytes = uploadInfo.totalBytes

    // Calculate percentage
    val progress = if (totalBytes > 0) {
      ((uploadedBytes * 100) / totalBytes).toInt()
    } else {
      0
    }

    // Create event
    val event = UploadEvent.Progress(
      uploadId = uploadId,
      progress = progress,
      uploadedBytes = uploadedBytes,
      totalBytes = totalBytes
    )

    // Send to JavaScript
    eventEmitter.emit(event)
  }

  /**
   * Called once when the upload completes successfully.
   *
   * The upload service calls this when it receives a successful
   * response from the server (usually HTTP 200 or 201).
   *
   * Example:
   * Server responds: HTTP 200 OK
   * Body: {"success": true, "fileId": "abc123"}
   *   ↓
   * onSuccess() is called
   */
  override fun onSuccess(
    context: Context,
    uploadInfo: UploadInfo,
    serverResponse: ServerResponse
  ) {
    val uploadId = uploadInfo.uploadId
    val responseCode = serverResponse.code
    val responseBody = serverResponse.bodyString

    Logger.i("Upload successful: $uploadId (HTTP $responseCode)")

    // Create event
    val event = UploadEvent.Completed(
      uploadId = uploadId,
      responseCode = responseCode,
      responseBody = responseBody
    )

    // Send to JavaScript
    eventEmitter.emit(event)
  }

  /**
   * Called when the upload fails with an error.
   *
   * This can happen for many reasons:
   * - Network connection lost
   * - Server returned error (HTTP 4xx or 5xx)
   * - File not found
   * - Permission denied
   * - User cancelled (special case)
   *
   * Example:
   * Network disconnects
   *   ↓
   * onError() is called with exception
   */
  override fun onError(
    context: Context,
    uploadInfo: UploadInfo,
    exception: Throwable
  ) {
    val uploadId = uploadInfo.uploadId

    // Special case: User cancelled the upload
    // This should fire a "Cancelled" event, not an "Error" event
    if (exception is UserCancelledUploadException) {
      Logger.i("Upload cancelled by user: $uploadId")

      // Create cancelled event
      val event = UploadEvent.Cancelled(uploadId)
      eventEmitter.emit(event)

      return
    }

    // It's a real error
    Logger.e("Upload failed: $uploadId", exception)

    val errorMessage = exception.message ?: "Unknown error"
    val errorCode = when (exception) {
      is UploadError -> "UPLOAD_ERROR"
      else -> "UNKNOWN_ERROR"
    }

    // Create error event
    val event = UploadEvent.Error(
      uploadId = uploadId,
      error = errorMessage,
      errorCode = errorCode
    )

    // Send to JavaScript
    eventEmitter.emit(event)
  }

  /**
   * Called after upload finishes (success or failure).
   *
   * This is used for cleanup. It's called AFTER onSuccess() or onError(),
   * so we don't need to send any events here.
   */
  override fun onCompleted(context: Context, uploadInfo: UploadInfo) {
    Logger.d("Upload completed (cleanup): ${uploadInfo.uploadId}")
    // No event needed - cleanup only
  }

  /**
   * Called when an upload completes while we're not observing it.
   *
   * This can happen if the app was closed and reopened while an
   * upload was running.
   *
   * Note: This method signature varies by upload service version.
   * Some versions don't have parameters.
   */
  override fun onCompletedWhileNotObserving() {
    Logger.d("Upload completed while not observing")
    // No action needed
  }
}

/**
 * Manager for setting up the global upload observer.
 *
 * This ensures we only create ONE observer for the entire app.
 *
 * Why singleton?
 * - We want ONE observer watching ALL uploads
 * - Creating multiple observers would duplicate events
 * - The observer lives for the entire app lifetime
 */
object UploadObserverManager {

  private var isObserverInitialized = false
  private var globalObserver: GlobalRequestObserver? = null

  /**
   * Sets up the global upload observer.
   *
   * Call this ONCE when the app starts uploading.
   * It's safe to call multiple times - it will only set up once.
   *
   * @param application App context
   * @param module BackgroundUploadModule for sending events
   */
  fun setupObserver(
    application: Application,
    module: BackgroundUploadModule
  ) {
    Logger.entering("setupObserver", "isInitialized" to isObserverInitialized)

    // Already set up? Skip!
    if (isObserverInitialized) {
      Logger.d("Observer already initialized, skipping setup")
      return
    }

    try {
      // Step 1: Create the event emitter
      val eventEmitter = UploadEventEmitter(module)
      Logger.d("✓ UploadEventEmitter created")

      // Step 2: Create the upload observer
      val uploadObserver = UploadObserver(eventEmitter)
      Logger.d("✓ UploadObserver created")

      // Step 3: Create the global observer
      // This subscribes to ALL upload events in the app
      globalObserver = GlobalRequestObserver(
        application = application,
        delegate = uploadObserver,
      )
      Logger.d("✓ GlobalRequestObserver created")

      // Mark as initialized
      isObserverInitialized = true

      Logger.i("✓ Global upload observer initialized successfully")

    } catch (e: Exception) {
      Logger.e("Failed to setup upload observer", e)
      throw UploadObserverException(
        "Failed to setup upload observer: ${e.message}",
        e
      )
    }

    Logger.exiting("setupObserver")
  }

  /**
   * Cleans up the observer.
   * Call this when the module is destroyed (app closes).
   */
  fun cleanup() {
    Logger.d("Cleaning up upload observer")

    globalObserver?.unregister()
    globalObserver = null
    isObserverInitialized = false

    Logger.i("✓ Upload observer cleaned up")
  }

  /**
   * Checks if the observer is set up.
   */
  fun isInitialized(): Boolean = isObserverInitialized
}

/**
 * Exception thrown when observer setup fails.
 */
class UploadObserverException(
  message: String,
  cause: Throwable? = null
) : Exception(message, cause)
