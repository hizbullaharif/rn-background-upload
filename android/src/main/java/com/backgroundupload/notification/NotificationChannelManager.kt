package com.backgroundupload.notification

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.backgroundupload.utils.Constants
import com.backgroundupload.utils.Logger
import net.gotev.uploadservice.UploadServiceConfig

/**
 * Manages notification channels for upload notifications.
 *
 * Android 8.0 (API 26) and above require notification channels.
 * This manager handles channel creation and configuration.
 *
 * Visual flow:
 * ┌──────────────────────────────────────────────┐
 * │ Android Version Check                        │
 * │  ├─ < Android 8.0 → No channel needed        │
 * │  └─ ≥ Android 8.0 → Create channel           │
 * │                                               │
 * │ Channel Creation                             │
 * │  ├─ Set importance (LOW - no sound)          │
 * │  ├─ Set name (user-visible)                  │
 * │  └─ Register with NotificationManager        │
 * │                                               │
 * │ Upload Service Initialization                │
 * │  └─ Link channel to upload service           │
 * └──────────────────────────────────────────────┘
 */
object NotificationChannelManager {

  /**
   * Creates a notification channel and initializes the upload service.
   *
   * This method:
   * 1. Creates notification channel (Android 8.0+)
   * 2. Initializes upload service with the channel
   * 3. Sets up debug logging if enabled
   *
   * @param application Application context
   * @param config Notification configuration
   * @param debugMode Whether to enable debug logging
   *
   * @throws NotificationChannelException if channel creation fails
   */
  fun setupNotificationChannel(
    application: Application,
    config: NotificationConfig,
    debugMode: Boolean = false
  ) {
    Logger.entering("setupNotificationChannel",
      "channelId" to config.channelId,
      "enabled" to config.enabled,
      "debugMode" to debugMode
    )

    try {
      // Only create channel on Android 8.0+
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        createNotificationChannel(application, config)
      } else {
        Logger.d("Android version < 8.0, notification channel not required")
      }

      // Initialize upload service
      initializeUploadService(application, config, debugMode)

      Logger.i("✓ Notification channel setup complete")

    } catch (e: Exception) {
      Logger.e("Failed to setup notification channel", e)
      throw NotificationChannelException(
        "Failed to setup notification channel: ${e.message}",
        e
      )
    }

    Logger.exiting("setupNotificationChannel")
  }

  /**
   * Creates a notification channel for upload notifications.
   *
   * Only called on Android 8.0 (API 26) and above.
   *
   * @param context Application context
   * @param config Notification configuration
   */
  private fun createNotificationChannel(
    context: Context,
    config: NotificationConfig
  ) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return
    }

    Logger.d("Creating notification channel: ${config.channelId}")

    // Create notification channel
    val channel = NotificationChannel(
      config.channelId,
      Constants.DEFAULT_NOTIFICATION_CHANNEL_NAME,
      NotificationManager.IMPORTANCE_LOW  // No sound, no vibration
    ).apply {
      description = "Notifications for file upload progress and status"

      // Configure channel settings
      enableVibration(false)
      enableLights(false)
      setShowBadge(true)

      // Sound settings
      if (!config.enableRingtone) {
        setSound(null, null)
      }
    }

    // Register channel with NotificationManager
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.createNotificationChannel(channel)

    Logger.i("✓ Notification channel created: ${config.channelId}")
    logChannelInfo(channel)
  }

  /**
   * Initializes the upload service with notification channel.
   *
   * @param application Application context
   * @param config Notification configuration
   * @param debugMode Whether to enable debug logging
   */
  private fun initializeUploadService(
    application: Application,
    config: NotificationConfig,
    debugMode: Boolean
  ) {
    Logger.d("Initializing upload service with channel: ${config.channelId}")

    // Initialize upload service
    UploadServiceConfig.initialize(
      context = application,
      defaultNotificationChannel = config.channelId,
      debug = debugMode
    )

    Logger.i("✓ Upload service initialized")
    Logger.d("  - Notification channel: ${config.channelId}")
    Logger.d("  - Debug mode: $debugMode")
  }

  /**
   * Logs notification channel information for debugging.
   *
   * @param channel The notification channel to log
   */
  private fun logChannelInfo(channel: NotificationChannel) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return
    }

    Logger.d("""
            |Notification Channel Info:
            |  ID: ${channel.id}
            |  Name: ${channel.name}
            |  Description: ${channel.description}
            |  Importance: ${getImportanceName(channel.importance)}
            |  Vibration: ${channel.shouldVibrate()}
            |  Lights: ${channel.shouldShowLights()}
            |  Badge: ${channel.canShowBadge()}
            |  Sound: ${channel.sound}
        """.trimMargin())
  }

  /**
   * Gets human-readable name for notification importance level.
   *
   * @param importance Importance constant
   * @return Human-readable name
   */
  private fun getImportanceName(importance: Int): String {
    return when (importance) {
      NotificationManager.IMPORTANCE_NONE -> "NONE (no notification)"
      NotificationManager.IMPORTANCE_MIN -> "MIN (collapse, no sound)"
      NotificationManager.IMPORTANCE_LOW -> "LOW (no sound, no vibration)"
      NotificationManager.IMPORTANCE_DEFAULT -> "DEFAULT (sound)"
      NotificationManager.IMPORTANCE_HIGH -> "HIGH (sound + heads-up)"
      NotificationManager.IMPORTANCE_MAX -> "MAX (sound + heads-up + critical)"
      else -> "UNKNOWN ($importance)"
    }
  }

  /**
   * Checks if a notification channel exists.
   *
   * @param context Application context
   * @param channelId Channel ID to check
   * @return true if channel exists, false otherwise
   */
  fun channelExists(context: Context, channelId: String): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return true // Channels not required on older versions
    }

    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channel = notificationManager.getNotificationChannel(channelId)

    return channel != null
  }

  /**
   * Deletes a notification channel.
   *
   * @param context Application context
   * @param channelId Channel ID to delete
   */
  fun deleteChannel(context: Context, channelId: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return
    }

    Logger.d("Deleting notification channel: $channelId")

    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    notificationManager.deleteNotificationChannel(channelId)

    Logger.i("✓ Notification channel deleted: $channelId")
  }
}

/**
 * Exception thrown when notification channel operations fail.
 *
 * @param message Error message
 * @param cause Original exception that caused the failure
 */
class NotificationChannelException(
  message: String,
  cause: Throwable? = null
) : Exception(message, cause)
