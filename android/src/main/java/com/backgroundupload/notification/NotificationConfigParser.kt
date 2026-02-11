package com.backgroundupload.notification

import com.backgroundupload.utils.Constants
import com.backgroundupload.utils.Logger
import com.facebook.react.bridge.ReadableMap
import com.facebook.react.bridge.ReadableType

/**
 * Parses notification configuration from JavaScript options.
 *
 * This object extracts notification-related settings from the JavaScript
 * options map and creates a NotificationConfig instance.
 */
object NotificationConfigParser {

  /**
   * Parses notification configuration from JavaScript options.
   *
   * @param options JavaScript options map (may be null)
   * @return NotificationConfig with values from options or defaults
   *
   * Expected options structure:
   * ```
   * {
   *   notification: {
   *     enabled: boolean,
   *     notificationChannel: string,
   *     enableRingTone: boolean,
   *     autoClear: boolean,
   *     onProgressTitle: string,
   *     onProgressMessage: string,
   *     onCompleteTitle: string,
   *     onCompleteMessage: string,
   *     onErrorTitle: string,
   *     onErrorMessage: string,
   *     onCancelledTitle: string,
   *     onCancelledMessage: string
   *   }
   * }
   * ```
   */
  fun parseNotificationConfig(options: ReadableMap?): NotificationConfig {
    Logger.entering("parseNotificationConfig")

    // If no options provided, use defaults
    if (options == null) {
      Logger.d("No options provided, using default notification config")
      return NotificationConfig.default()
    }

    // Check if notification config exists
    if (!options.hasKey(Constants.Fields.NOTIFICATION)) {
      Logger.d("No notification config in options, using defaults")
      return NotificationConfig.default()
    }

    // Check if notification field is a map
    if (options.getType(Constants.Fields.NOTIFICATION) != ReadableType.Map) {
      Logger.w("Notification field is not a map, using defaults")
      return NotificationConfig.default()
    }

    val notificationOptions = options.getMap(Constants.Fields.NOTIFICATION)!!

    // Parse individual fields
    val config = NotificationConfig(
      enabled = parseEnabled(notificationOptions),
      channelId = parseChannelId(notificationOptions),
      enableRingtone = parseEnableRingtone(notificationOptions),
      autoClearOnSuccess = parseAutoClear(notificationOptions),
      progressTitle = parseProgressTitle(notificationOptions),
      progressMessage = parseProgressMessage(notificationOptions),
      successTitle = parseSuccessTitle(notificationOptions),
      successMessage = parseSuccessMessage(notificationOptions),
      errorTitle = parseErrorTitle(notificationOptions),
      errorMessage = parseErrorMessage(notificationOptions),
      cancelledTitle = parseCancelledTitle(notificationOptions),
      cancelledMessage = parseCancelledMessage(notificationOptions)
    )

    // Sanitize and validate
    val sanitizedConfig = config.sanitized()

    if (!config.isValid()) {
      val errors = config.validate()
      Logger.w("Notification config had issues: ${errors.joinToString(", ")}")
      Logger.d("Using sanitized config: $sanitizedConfig")
    }

    Logger.d("✓ Notification config parsed: $sanitizedConfig")
    Logger.exiting("parseNotificationConfig", sanitizedConfig)

    return sanitizedConfig
  }

  // ═══════════════════════════════════════════════════════════
  // Field Parsers (Private)
  // ═══════════════════════════════════════════════════════════

  private fun parseEnabled(options: ReadableMap): Boolean {
    return getBooleanOrDefault(
      options,
      Constants.Fields.ENABLED,
      Constants.DEFAULT_NOTIFICATION_ENABLED
    )
  }

  private fun parseChannelId(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.NOTIFICATION_CHANNEL,
      Constants.DEFAULT_NOTIFICATION_CHANNEL_ID
    )
  }

  private fun parseEnableRingtone(options: ReadableMap): Boolean {
    return getBooleanOrDefault(
      options,
      Constants.Fields.ENABLE_RINGTONE,
      Constants.DEFAULT_ENABLE_RINGTONE
    )
  }

  private fun parseAutoClear(options: ReadableMap): Boolean {
    return getBooleanOrDefault(
      options,
      Constants.Fields.AUTO_CLEAR,
      Constants.DEFAULT_AUTO_CLEAR_ON_SUCCESS
    )
  }

  private fun parseProgressTitle(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_PROGRESS_TITLE,
      Constants.DEFAULT_PROGRESS_TITLE
    )
  }

  private fun parseProgressMessage(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_PROGRESS_MESSAGE,
      Constants.DEFAULT_PROGRESS_MESSAGE
    )
  }

  private fun parseSuccessTitle(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_COMPLETE_TITLE,
      Constants.DEFAULT_SUCCESS_TITLE
    )
  }

  private fun parseSuccessMessage(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_COMPLETE_MESSAGE,
      Constants.DEFAULT_SUCCESS_MESSAGE
    )
  }

  private fun parseErrorTitle(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_ERROR_TITLE,
      Constants.DEFAULT_ERROR_TITLE
    )
  }

  private fun parseErrorMessage(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_ERROR_MESSAGE,
      Constants.DEFAULT_ERROR_MESSAGE
    )
  }

  private fun parseCancelledTitle(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_CANCELLED_TITLE,
      Constants.DEFAULT_CANCELLED_TITLE
    )
  }

  private fun parseCancelledMessage(options: ReadableMap): String {
    return getStringOrDefault(
      options,
      Constants.Fields.ON_CANCELLED_MESSAGE,
      Constants.DEFAULT_CANCELLED_MESSAGE
    )
  }

  // ═══════════════════════════════════════════════════════════
  // Helper Methods
  // ═══════════════════════════════════════════════════════════

  /**
   * Safely gets a boolean value from ReadableMap with default fallback.
   */
  private fun getBooleanOrDefault(
    options: ReadableMap,
    key: String,
    default: Boolean
  ): Boolean {
    return if (options.hasKey(key) && options.getType(key) == ReadableType.Boolean) {
      options.getBoolean(key)
    } else {
      default
    }
  }

  /**
   * Safely gets a string value from ReadableMap with default fallback.
   */
  private fun getStringOrDefault(
    options: ReadableMap,
    key: String,
    default: String
  ): String {
    return if (options.hasKey(key) && options.getType(key) == ReadableType.String) {
      options.getString(key) ?: default
    } else {
      default
    }
  }
}
