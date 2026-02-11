package com.backgroundupload

import com.facebook.react.bridge.*
import com.facebook.react.module.annotations.ReactModule
import java.io.File
import android.webkit.MimeTypeMap
import android.util.Log
import com.backgroundupload.utils.Constants
import com.backgroundupload.validation.InputValidator
import com.backgroundupload.validation.ValidationResult
import com.backgroundupload.utils.Logger
import com.backgroundupload.http.HttpStackConfigurator
import com.backgroundupload.upload.UploadConfigParser
import com.backgroundupload.upload.UploadConfig
import com.backgroundupload.notification.NotificationConfigParser
import com.backgroundupload.notification.NotificationChannelManager
import com.backgroundupload.notification.NotificationConfig
import com.backgroundupload.observers.UploadObserverManager
import android.app.Application
import net.gotev.uploadservice.protocols.binary.BinaryUploadRequest
import net.gotev.uploadservice.protocols.multipart.MultipartUploadRequest
import net.gotev.uploadservice.data.UploadNotificationConfig
import net.gotev.uploadservice.data.UploadNotificationStatusConfig
import net.gotev.uploadservice.data.UploadNotificationAction
import net.gotev.uploadservice.extensions.getCancelUploadIntent
import net.gotev.uploadservice.UploadService
import com.facebook.react.modules.core.DeviceEventManagerModule

@ReactModule(name = BackgroundUploadModule.NAME)
class BackgroundUploadModule(
  reactContext: ReactApplicationContext
) : NativeBackgroundUploadSpec(reactContext) {

  override fun getName(): String = Constants.MODULE_NAME


 /**
   * Starts a file upload with background support and notifications.
   *
   * @param options Upload configuration options
   * @param promise Returns upload ID or rejects with error
   *
   * Required options:
   * - url: String          - Upload endpoint URL
   * - path: String         - Absolute file path to upload
   *
   * Optional options:
   * - type: String         - "raw" or "multipart" (default: "raw")
   * - field: String        - Field name for multipart (required if type="multipart")
   * - method: String       - HTTP method (default: "POST")
   * - maxRetries: Number   - Max retry attempts (default: 2)
   * - customUploadId: String - Custom upload ID (optional)
   * - headers: Map         - HTTP headers
   * - parameters: Map      - Form parameters (multipart only)
   * - notification: Map    - Notification configuration
   * - HTTP config: followRedirects, connectTimeout, writeTimeout, readTimeout
   */
  override fun startUpload(options: ReadableMap?, promise: Promise) {
    Logger.entering("startUpload", "options" to options)

    try {
      // ═══════════════════════════════════════════════════════════
      // PHASE 1: INPUT VALIDATION
      // ═══════════════════════════════════════════════════════════

      Logger.d("Phase 1: Validating input options...")

      when (val validationResult = InputValidator.validateUploadOptions(options)) {
        is ValidationResult.Success -> {
          Logger.d("✓ Phase 1 complete: Input validation passed")
          val validatedOptions = validationResult.data

          // ═══════════════════════════════════════════════════════════
          // PHASE 2: HTTP STACK CONFIGURATION
          // ═══════════════════════════════════════════════════════════


          Logger.d("Phase 2: Configuring HTTP stack...")

          try {
            // Configure HTTP client with options from JavaScript
            HttpStackConfigurator.configureFromOptions(validatedOptions)
            Logger.d("✓ Phase 2 complete: HTTP stack configured")
          } catch (e: Exception) {
            Logger.e("Phase 2 failed: HTTP stack configuration error", e)
            promise.reject(
              Constants.ErrorCodes.UNKNOWN_ERROR,
              "Failed to configure HTTP stack: ${e.message}",
              e
            )
            return
          }
          // ═══════════════════════════════════════════════════════════
          // PHASE 3: UPLOAD CONFIGURATION PARSING
          // ═══════════════════════════════════════════════════════════

          Logger.d("Phase 3: Parsing upload configuration...")

          val uploadConfig: UploadConfig = when (val configResult = UploadConfigParser.parseUploadConfig(validatedOptions)) {
            is ValidationResult.Success -> {
              Logger.d("✓ Phase 3 complete: Upload configuration parsed")
              Logger.d("Upload config: ${configResult.data}")
              configResult.data
            }
            is ValidationResult.Failure -> {
              Logger.w("✗ Phase 3 failed: ${configResult.errorMessage}")
              promise.reject(
                configResult.errorCode,
                configResult.errorMessage
              )
              return
            }
          }
          // ═══════════════════════════════════════════════════════════
          // PHASE 4: NOTIFICATION SETUP
          // ═══════════════════════════════════════════════════════════

          val notificationConfig: NotificationConfig = try {
            // Parse notification configuration
            val config = NotificationConfigParser.parseNotificationConfig(validatedOptions)
            Logger.d("Notification config: $config")

            // Create notification channel and initialize upload service
            val application = reactApplicationContext.applicationContext as Application
            NotificationChannelManager.setupNotificationChannel(
              application,
              config,
              debugMode = false  // Disable debug logging for production
            )

            Logger.d("✓ Phase 4 complete: Notification setup complete")
            config
          } catch (e: Exception) {
            Logger.e("Phase 4 failed: Notification setup error", e)
            promise.reject(
              Constants.ErrorCodes.UNKNOWN_ERROR,
              "Failed to setup notifications: ${e.message}",
              e
            )
            return
          }

          // ═══════════════════════════════════════════════════════════
          // PHASE 5: OBSERVER SETUP
          // ═══════════════════════════════════════════════════════════
          Logger.d("Phase 5: Setting up upload observer...")

          try {
            // Setup global upload observer (only once)
            // This watches ALL uploads and sends events to JavaScript
            val application = reactApplicationContext.applicationContext as Application
            UploadObserverManager.setupObserver(
              application = application,
              module = this
            )

            Logger.d("✓ Phase 5 complete: Upload observer ready")
            Logger.d("Observer will now watch for upload events and send to JavaScript")

          } catch (e: Exception) {
            Logger.e("Phase 5 failed: Observer setup error", e)
            promise.reject(
              Constants.ErrorCodes.UNKNOWN_ERROR,
              "Failed to setup upload observer: ${e.message}",
              e
            )
            return
          }


          // ═══════════════════════════════════════════════════════════
          // PHASE 6: CREATE UPLOAD REQUEST
          // ═══════════════════════════════════════════════════════════

          Logger.d("Phase 6: Creating upload request...")

          val request = try {
            if (uploadConfig.isBinary()) {
              // Binary/Raw upload - file sent directly as request body
              Logger.d("Creating BinaryUploadRequest")
              Logger.d("  URL: ${uploadConfig.url}")
              Logger.d("  File: ${uploadConfig.filePath}")

              BinaryUploadRequest(reactApplicationContext, uploadConfig.url)
                .setFileToUpload(uploadConfig.filePath)

            } else {
              // Multipart upload - file sent as form field
              Logger.d("Creating MultipartUploadRequest")
              Logger.d("  URL: ${uploadConfig.url}")
              Logger.d("  File: ${uploadConfig.filePath}")
              Logger.d("  Field: ${uploadConfig.field}")

              MultipartUploadRequest(reactApplicationContext, uploadConfig.url)
                .addFileToUpload(uploadConfig.filePath, uploadConfig.field!!)
            }
          } catch (e: Exception) {
            Logger.e("Phase 6 failed: Request creation error", e)
            promise.reject(
              Constants.ErrorCodes.UPLOAD_FAILED,
              "Failed to create upload request: ${e.message}",
              e
            )
            return
          }

          // Set HTTP method and retry configuration
          request
            .setMethod(uploadConfig.method)
            .setMaxRetries(uploadConfig.maxRetries)

          // Set custom upload ID if provided
          if (uploadConfig.customUploadId != null) {
            Logger.d("Setting custom upload ID: ${uploadConfig.customUploadId}")
            request.setUploadID(uploadConfig.customUploadId)
          }

          Logger.d("✓ Phase 6 complete: Upload request created")
          Logger.d("  Method: ${uploadConfig.method}")
          Logger.d("  Max retries: ${uploadConfig.maxRetries}")
          Logger.d("  Type: ${uploadConfig.type}")


          // ═══════════════════════════════════════════════════════════
          // PHASE 7: CONFIGURE NOTIFICATIONS
          // ═══════════════════════════════════════════════════════════

          Logger.d("Phase 7: Configuring notification details...")

          if (notificationConfig.enabled) {
            Logger.d("Notifications enabled, configuring...")

            try {
              // Attach notification config to the request
              // The lambda receives context and uploadId for creating cancel intent
              request.setNotificationConfig { context, uploadId ->
                // Create cancel action for the progress notification
                val cancelAction = UploadNotificationAction(
                  icon = android.R.drawable.ic_menu_close_clear_cancel,
                  title = "Cancel",
                  intent = context.getCancelUploadIntent(uploadId)
                )

                UploadNotificationConfig(
                  notificationChannelId = notificationConfig.channelId,
                  isRingToneEnabled = notificationConfig.enableRingtone,

                  // Progress notification with cancel action
                  progress = UploadNotificationStatusConfig(
                    title = notificationConfig.progressTitle,
                    message = notificationConfig.progressMessage,
                    actions = arrayListOf(cancelAction)
                  ),

                  // Success notification
                  success = UploadNotificationStatusConfig(
                    title = notificationConfig.successTitle,
                    message = notificationConfig.successMessage,
                    autoClear = notificationConfig.autoClearOnSuccess
                  ),

                  // Error notification
                  error = UploadNotificationStatusConfig(
                    title = notificationConfig.errorTitle,
                    message = notificationConfig.errorMessage
                  ),

                  // Cancelled notification
                  cancelled = UploadNotificationStatusConfig(
                    title = notificationConfig.cancelledTitle,
                    message = notificationConfig.cancelledMessage
                  )
                )
              }

              Logger.d("✓ Phase 7 complete: Notifications configured")
              Logger.d("  Channel: ${notificationConfig.channelId}")
              Logger.d("  Ring tone: ${notificationConfig.enableRingtone}")
              Logger.d("  Auto clear: ${notificationConfig.autoClearOnSuccess}")

            } catch (e: Exception) {
              Logger.e("Phase 7 failed: Notification configuration error", e)
              promise.reject(
                Constants.ErrorCodes.UNKNOWN_ERROR,
                "Failed to configure notifications: ${e.message}",
                e
              )
              return
            }

          } else {
            Logger.d("Notifications disabled, skipping configuration")
            Logger.d("✓ Phase 7 complete: No notifications")
          }

          // ═══════════════════════════════════════════════════════════
          // PHASE 8: ADD PARAMETERS (for multipart uploads)
          // ═══════════════════════════════════════════════════════════

          Logger.d("Phase 8: Adding parameters...")

          if (uploadConfig.isMultipart() && uploadConfig.parameters.isNotEmpty()) {
            Logger.d("Adding ${uploadConfig.parameters.size} parameters to multipart request")

            try {
              // Cast to MultipartUploadRequest (safe because we created it as multipart)
              val multipartRequest = request as? MultipartUploadRequest

              if (multipartRequest == null) {
                Logger.e("Phase 8 failed: Request is not MultipartUploadRequest")
                promise.reject(
                  Constants.ErrorCodes.UPLOAD_FAILED,
                  "Cannot add parameters to non-multipart request",
                  null
                )
                return
              }

              // Add each parameter to the request
              uploadConfig.parameters.forEach { (key, value) ->
                Logger.d("  Adding parameter: $key = $value")
                multipartRequest.addParameter(key, value)
              }

              Logger.d("✓ Phase 8 complete: ${uploadConfig.parameters.size} parameters added")

            } catch (e: Exception) {
              Logger.e("Phase 8 failed: Parameter addition error", e)
              promise.reject(
                Constants.ErrorCodes.UPLOAD_FAILED,
                "Failed to add parameters: ${e.message}",
                e
              )
              return
            }

          } else if (uploadConfig.isBinary() && uploadConfig.parameters.isNotEmpty()) {
            // Warning: parameters provided for binary upload (will be ignored)
            Logger.w("Parameters provided for binary upload will be ignored")
            Logger.w("Binary uploads do not support form parameters")
            Logger.d("✓ Phase 8 complete: No parameters (binary upload)")

          } else {
            Logger.d("No parameters to add")
            Logger.d("✓ Phase 8 complete: No parameters")
          }

          // ═══════════════════════════════════════════════════════════
          // PHASE 9: ADD HEADERS
          // ═══════════════════════════════════════════════════════════

          Logger.d("Phase 9: Adding headers...")

          if (uploadConfig.headers.isNotEmpty()) {
            Logger.d("Adding ${uploadConfig.headers.size} headers to request")

            try {
              // Add each header to the request
              uploadConfig.headers.forEach { (key, value) ->
                Logger.d("  Adding header: $key = $value")
                request.addHeader(key, value)
              }

              Logger.d("✓ Phase 9 complete: ${uploadConfig.headers.size} headers added")

            } catch (e: Exception) {
              Logger.e("Phase 9 failed: Header addition error", e)
              promise.reject(
                Constants.ErrorCodes.UPLOAD_FAILED,
                "Failed to add headers: ${e.message}",
                e
              )
              return
            }

          } else {
            Logger.d("No headers to add")
            Logger.d("✓ Phase 9 complete: No headers")
          }
          // ═══════════════════════════════════════════════════════════
          // PHASE 10: START UPLOAD & RETURN ID
          // ═══════════════════════════════════════════════════════════


          Logger.d("Phase 10: Starting upload...")

          try {
            // Start the upload and get the upload ID
            val uploadId = request.startUpload()

            Logger.i("✓✓✓ UPLOAD STARTED SUCCESSFULLY ✓✓✓")
            Logger.i("Upload ID: $uploadId")
            Logger.i("URL: ${uploadConfig.url}")
            Logger.i("File: ${uploadConfig.filePath}")
            Logger.i("Method: ${uploadConfig.method}")
            Logger.i("Type: ${uploadConfig.type}")

            // Resolve the promise with the upload ID
            promise.resolve(uploadId)

            Logger.exiting("startUpload", "uploadId" to uploadId)

          } catch (e: Exception) {
            Logger.e("Phase 10 failed: Upload start error", e)
            Logger.e("✗✗✗ UPLOAD FAILED TO START ✗✗✗")

            promise.reject(
              Constants.ErrorCodes.UPLOAD_FAILED,
              "Failed to start upload: ${e.message}",
              e
            )

            Logger.exiting("startUpload", "error" to e.message)
          }

        }

        is ValidationResult.Failure -> {
          Logger.w("✗ Phase 1 failed: ${validationResult.errorMessage}")
          promise.reject(
            validationResult.errorCode,
            validationResult.errorMessage
          )
        }
      }

    } catch (e: Exception) {
      Logger.e("Unexpected error in startUpload", e)
      promise.reject(
        Constants.ErrorCodes.UNKNOWN_ERROR,
        "Unexpected error: ${e.message}",
        e
      )
    }

    Logger.exiting("startUpload")
  }

  /**
   * Cancels an active upload by its ID.
   *
   * @param uploadId The ID returned from startUpload
   * @param promise Returns true if cancellation was initiated successfully
   *
   * Uses Gotev UploadService.stopUpload() which:
   * - Stops the upload task
   * - Triggers the onCancelled callback in UploadObserver
   * - Updates the notification to show cancelled state
   */
  override fun cancelUpload(uploadId: String?, promise: Promise) {
    Logger.entering("cancelUpload", "uploadId" to uploadId)

    // Validate input
    if (uploadId.isNullOrBlank()) {
      Logger.w("cancelUpload called with null or blank uploadId")
      promise.reject(
        Constants.ErrorCodes.INVALID_INPUT,
        "Upload ID cannot be null or empty"
      )
      return
    }

    try {
      // Use Gotev UploadService to stop the upload
      // This will trigger the UserCancelledUploadException in UploadObserver
      // which then emits the 'cancelled' event to JavaScript
      UploadService.stopUpload(uploadId)
      
      Logger.i("✓ Upload cancellation initiated: $uploadId")
      promise.resolve(true)

    } catch (e: Exception) {
      Logger.e("Failed to cancel upload: $uploadId", e)
      promise.reject(
        Constants.ErrorCodes.UPLOAD_CANCELLED,
        "Failed to cancel upload: ${e.message}",
        e
      )
    }

    Logger.exiting("cancelUpload")
  }

  /**
   * Gets file information for the specified path.
   *
   * @param path Absolute file path (e.g., "/storage/emulated/0/Download/video.mp4")
   * @param promise Returns file info object or error
   *
   * Returns:
   * {
   *   name: string,           // File name with extension
   *   path: string,           // Absolute file path
   *   exists: boolean,        // Whether file exists
   *   isFile: boolean,        // Whether it's a file (not directory)
   *   isReadable: boolean,    // Whether file can be read
   *   size: string,           // File size in bytes (as string for >2GB support)
   *   extension: string,      // File extension without dot
   *   mimeType: string,       // MIME type (e.g., "video/mp4")
   *   lastModified: number,   // Last modified timestamp (ms)
   *   isHidden: boolean       // Whether file is hidden
   * }
   */
  override fun getFileInfo(path: String?, promise: Promise) {
    // Input validation
    if (path.isNullOrBlank()) {
      promise.reject(
        "INVALID_PATH",
        "File path cannot be null or empty"
      )
      return
    }

    try {
      val file = File(path)
      val result = Arguments.createMap()

      // Always include file name (even if file doesn't exist)
      result.putString("name", file.name)
      result.putString("path", file.absolutePath)

      // Check if file exists
      if (!file.exists()) {
        result.putBoolean("exists", false)
        result.putBoolean("isReadable", false)
        promise.resolve(result)
        return
      }

      // File exists - gather all information
      result.putBoolean("exists", true)

      // Check if it's actually a file (not a directory)
      if (!file.isFile) {
        result.putBoolean("isFile", false)
        result.putString("error", "Path points to a directory, not a file")
        promise.resolve(result)
        return
      }

      result.putBoolean("isFile", true)

      // Check if file is readable
      val isReadable = file.canRead()
      result.putBoolean("isReadable", isReadable)

      if (!isReadable) {
        result.putString("error", "File exists but is not readable. Check permissions.")
      }

      // File size (as string to support files > 2GB)
      // JavaScript Number.MAX_SAFE_INTEGER is 9,007,199,254,740,991 (~9 PB)
      // So string is safer for large files
      result.putString("size", file.length().toString())

      // Get file extension
      val extension = getFileExtension(file.name)
      result.putString("extension", extension)

      // Get MIME type
      val mimeType = getMimeType(extension)
      result.putString("mimeType", mimeType ?: "application/octet-stream")

      // Last modified timestamp
      result.putDouble("lastModified", file.lastModified().toDouble())

      // Additional useful info
      result.putBoolean("isHidden", file.isHidden)

      promise.resolve(result)

    } catch (e: SecurityException) {
      // Permission denied
      Log.e(NAME, "Permission denied accessing file: $path", e)
      promise.reject(
        "PERMISSION_DENIED",
        "Permission denied accessing file: ${e.message}",
        e
      )
    } catch (e: Exception) {
      // Any other error
      Log.e(NAME, "Error getting file info: $path", e)
      promise.reject(
        "FILE_INFO_ERROR",
        "Error getting file info: ${e.message}",
        e
      )
    }
  }

  /**
   * Extracts file extension from filename.
   * Handles edge cases like multiple dots, no extension, hidden files.
   *
   * Examples:
   * - "video.mp4" -> "mp4"
   * - "archive.tar.gz" -> "gz"
   * - ".htaccess" -> "" (hidden file without extension)
   * - "README" -> "" (no extension)
   */
  private fun getFileExtension(fileName: String): String {
    val lastDotIndex = fileName.lastIndexOf('.')

    return when {
      // No dot found
      lastDotIndex == -1 -> ""

      // Dot is the first character (hidden file like .htaccess)
      lastDotIndex == 0 -> ""

      // Dot is the last character (invalid)
      lastDotIndex == fileName.length - 1 -> ""

      // Valid extension
      else -> fileName.substring(lastDotIndex + 1).lowercase()
    }
  }

  /**
   * Gets MIME type from file extension.
   * Uses Android's MimeTypeMap with fallbacks for common types.
   *
   * @param extension File extension without dot (e.g., "mp4", "jpg")
   * @return MIME type string or null if unknown
   */
  private fun getMimeType(extension: String): String? {
    if (extension.isEmpty()) {
      return null
    }

    // First try Android's built-in MIME type map
    val mimeType = MimeTypeMap.getSingleton()
      .getMimeTypeFromExtension(extension.lowercase())

    // If found, return it
    if (mimeType != null) {
      return mimeType
    }

    // Fallback for common types that might not be in MimeTypeMap
    return when (extension.lowercase()) {
      // Video
      "mp4" -> "video/mp4"
      "mov" -> "video/quicktime"
      "avi" -> "video/x-msvideo"
      "mkv" -> "video/x-matroska"
      "webm" -> "video/webm"
      "flv" -> "video/x-flv"
      "m4v" -> "video/x-m4v"

      // Audio
      "mp3" -> "audio/mpeg"
      "m4a" -> "audio/mp4"
      "wav" -> "audio/wav"
      "flac" -> "audio/flac"
      "ogg" -> "audio/ogg"
      "aac" -> "audio/aac"

      // Images
      "jpg", "jpeg" -> "image/jpeg"
      "png" -> "image/png"
      "gif" -> "image/gif"
      "webp" -> "image/webp"
      "bmp" -> "image/bmp"
      "svg" -> "image/svg+xml"
      "heic" -> "image/heic"
      "heif" -> "image/heif"

      // Documents
      "pdf" -> "application/pdf"
      "doc" -> "application/msword"
      "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
      "xls" -> "application/vnd.ms-excel"
      "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
      "ppt" -> "application/vnd.ms-powerpoint"
      "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
      "txt" -> "text/plain"
      "csv" -> "text/csv"

      // Archives
      "zip" -> "application/zip"
      "rar" -> "application/x-rar-compressed"
      "7z" -> "application/x-7z-compressed"
      "tar" -> "application/x-tar"
      "gz" -> "application/gzip"

      // Code
      "json" -> "application/json"
      "xml" -> "application/xml"
      "html" -> "text/html"
      "css" -> "text/css"
      "js" -> "application/javascript"

      // Unknown
      else -> null
    }
  }

  override fun addListener(eventName: String?) {
    // Required by React Native for event emitters
    // Keep track of listeners count if needed
  }

  override fun removeListeners(count: Double) {
    // Required by React Native for event emitters
    // Decrease listener count by the specified amount
  }

  companion object {
    const val NAME = "BackgroundUpload"
  }
  /**
   * Sends upload progress event to JavaScript.
   * Public wrapper for protected emitOnProgress().
   */
  fun sendProgressEvent(params: WritableMap) {
    emitOnProgress(params)
  }

  /**
   * Sends upload completed event to JavaScript.
   * Public wrapper for protected emitOnCompleted().
   */
  fun sendCompletedEvent(params: WritableMap) {
    emitOnCompleted(params)
  }

  /**
   * Sends upload error event to JavaScript.
   */
  fun sendErrorEvent(params: WritableMap) {
    emitOnError(params)
  }

  /**
   * Sends upload cancelled event to JavaScript.
   * Public wrapper for protected emitOnCancelled().
   */
  fun sendCancelledEvent(params: WritableMap) {
    emitOnCancelled(params)
  }
}
