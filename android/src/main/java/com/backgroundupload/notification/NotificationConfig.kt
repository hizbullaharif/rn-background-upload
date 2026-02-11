package com.backgroundupload.notification

import com.backgroundupload.utils.Constants

/**
 * Configuration for upload progress notifications.
 *
 * This data class encapsulates all notification-related settings,
 * including messages for different upload states.
 *
 * Notification States:
 * ┌─────────────────────────────────────┐
 * │ PROGRESS: Upload in progress        │
 * │ "Uploading... 45%"                  │
 * ├─────────────────────────────────────┤
 * │ SUCCESS: Upload completed           │
 * │ "Upload Complete! ✓"                │
 * ├─────────────────────────────────────┤
 * │ ERROR: Upload failed                │
 * │ "Upload Failed ✗"                   │
 * ├─────────────────────────────────────┤
 * │ CANCELLED: Upload cancelled         │
 * │ "Upload Cancelled ⊗"                │
 * └─────────────────────────────────────┘
 */
data class NotificationConfig(
  val enabled: Boolean = Constants.DEFAULT_NOTIFICATION_ENABLED,
  val channelId: String = Constants.DEFAULT_NOTIFICATION_CHANNEL_ID,
  val enableRingtone: Boolean = Constants.DEFAULT_ENABLE_RINGTONE,
  val autoClearOnSuccess: Boolean = Constants.DEFAULT_AUTO_CLEAR_ON_SUCCESS,

  // Progress notification
  val progressTitle: String = Constants.DEFAULT_PROGRESS_TITLE,
  val progressMessage: String = Constants.DEFAULT_PROGRESS_MESSAGE,

  // Success notification
  val successTitle: String = Constants.DEFAULT_SUCCESS_TITLE,
  val successMessage: String = Constants.DEFAULT_SUCCESS_MESSAGE,

  // Error notification
  val errorTitle: String = Constants.DEFAULT_ERROR_TITLE,
  val errorMessage: String = Constants.DEFAULT_ERROR_MESSAGE,

  // Cancelled notification
  val cancelledTitle: String = Constants.DEFAULT_CANCELLED_TITLE,
  val cancelledMessage: String = Constants.DEFAULT_CANCELLED_MESSAGE
) {

  /**
   * Validates this notification configuration.
   *
   * @return List of validation errors (empty if valid)
   */
  fun validate(): List<String> {
    val errors = mutableListOf<String>()

    if (enabled) {
      if (channelId.isBlank()) {
        errors.add("Channel ID cannot be blank when notifications are enabled")
      }

      // Titles should not be blank for better UX
      if (progressTitle.isBlank()) {
        errors.add("Progress title should not be blank")
      }
      if (successTitle.isBlank()) {
        errors.add("Success title should not be blank")
      }
      if (errorTitle.isBlank()) {
        errors.add("Error title should not be blank")
      }
      if (cancelledTitle.isBlank()) {
        errors.add("Cancelled title should not be blank")
      }
    }

    return errors
  }

  /**
   * Checks if this configuration is valid.
   *
   * @return true if valid, false otherwise
   */
  fun isValid(): Boolean = validate().isEmpty()

  /**
   * Returns a sanitized version of this config with non-blank strings.
   * Replaces blank strings with defaults.
   *
   * @return Sanitized NotificationConfig
   */
  fun sanitized(): NotificationConfig {
    return copy(
      progressTitle = progressTitle.ifBlank { Constants.DEFAULT_PROGRESS_TITLE },
      progressMessage = progressMessage.ifBlank { Constants.DEFAULT_PROGRESS_MESSAGE },
      successTitle = successTitle.ifBlank { Constants.DEFAULT_SUCCESS_TITLE },
      successMessage = successMessage.ifBlank { Constants.DEFAULT_SUCCESS_MESSAGE },
      errorTitle = errorTitle.ifBlank { Constants.DEFAULT_ERROR_TITLE },
      errorMessage = errorMessage.ifBlank { Constants.DEFAULT_ERROR_MESSAGE },
      cancelledTitle = cancelledTitle.ifBlank { Constants.DEFAULT_CANCELLED_TITLE },
      cancelledMessage = cancelledMessage.ifBlank { Constants.DEFAULT_CANCELLED_MESSAGE }
    )
  }

  override fun toString(): String {
    return """
            NotificationConfig(
              enabled=$enabled,
              channelId='$channelId',
              enableRingtone=$enableRingtone,
              autoClearOnSuccess=$autoClearOnSuccess,
              progress=('$progressTitle', '$progressMessage'),
              success=('$successTitle', '$successMessage'),
              error=('$errorTitle', '$errorMessage'),
              cancelled=('$cancelledTitle', '$cancelledMessage')
            )
        """.trimIndent()
  }

  companion object {
    /**
     * Creates a default notification configuration.
     *
     * @return NotificationConfig with all default values
     */
    fun default(): NotificationConfig = NotificationConfig()

    /**
     * Creates a notification configuration with notifications disabled.
     *
     * @return NotificationConfig with enabled=false
     */
    fun disabled(): NotificationConfig = NotificationConfig(enabled = false)
  }
}
