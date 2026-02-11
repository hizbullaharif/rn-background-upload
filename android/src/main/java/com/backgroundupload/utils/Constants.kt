package com.backgroundupload.utils

/**
 * Centralized constants for the Background Upload module.
 *
 * This file contains all constant values used throughout the module
 * to maintain consistency and make updates easier.
 */
object Constants {

    // ═══════════════════════════════════════════════════════════
    // Module Information
    // ═══════════════════════════════════════════════════════════

    const val MODULE_NAME = "BackgroundUpload"
    const val LOG_TAG = "BackgroundUpload"

    // ═══════════════════════════════════════════════════════════
    // Notification Channel
    // ═══════════════════════════════════════════════════════════

    const val DEFAULT_NOTIFICATION_CHANNEL_ID = "BackgroundUploadChannel"
    const val DEFAULT_NOTIFICATION_CHANNEL_NAME = "Background Upload Channel"

    // ═══════════════════════════════════════════════════════════
    // HTTP Configuration Defaults
    // ═══════════════════════════════════════════════════════════

    const val DEFAULT_CONNECT_TIMEOUT_SECONDS = 15L
    const val DEFAULT_WRITE_TIMEOUT_SECONDS = 30L
    const val DEFAULT_READ_TIMEOUT_SECONDS = 30L
    const val DEFAULT_FOLLOW_REDIRECTS = true
    const val DEFAULT_FOLLOW_SSL_REDIRECTS = true
    const val DEFAULT_RETRY_ON_CONNECTION_FAILURE = true

    // ═══════════════════════════════════════════════════════════
    // Upload Configuration Defaults
    // ═══════════════════════════════════════════════════════════

    const val DEFAULT_HTTP_METHOD = "POST"
    const val DEFAULT_MAX_RETRIES = 2
    const val DEFAULT_UPLOAD_TYPE = "raw"

    // ═══════════════════════════════════════════════════════════
    // Notification Defaults
    // ═══════════════════════════════════════════════════════════

    const val DEFAULT_NOTIFICATION_ENABLED = true
    const val DEFAULT_ENABLE_RINGTONE = false
    const val DEFAULT_AUTO_CLEAR_ON_SUCCESS = true

    const val DEFAULT_PROGRESS_TITLE = "Uploading..."
    const val DEFAULT_PROGRESS_MESSAGE = "Upload in progress"

    const val DEFAULT_SUCCESS_TITLE = "Upload Complete"
    const val DEFAULT_SUCCESS_MESSAGE = "File uploaded successfully"

    const val DEFAULT_ERROR_TITLE = "Upload Failed"
    const val DEFAULT_ERROR_MESSAGE = "Upload failed. Please try again."

    const val DEFAULT_CANCELLED_TITLE = "Upload Cancelled"
    const val DEFAULT_CANCELLED_MESSAGE = "Upload was cancelled"

    // ═══════════════════════════════════════════════════════════
    // Event Names (for JavaScript events)
    // ═══════════════════════════════════════════════════════════

    const val EVENT_UPLOAD_PROGRESS = "BackgroundUpload-progress"
    const val EVENT_UPLOAD_COMPLETED = "BackgroundUpload-completed"
    const val EVENT_UPLOAD_ERROR = "BackgroundUpload-error"
    const val EVENT_UPLOAD_CANCELLED = "BackgroundUpload-cancelled"

    // ═══════════════════════════════════════════════════════════
    // Error Codes
    // ═══════════════════════════════════════════════════════════

    object ErrorCodes {
        // Input validation errors
        const val INVALID_INPUT = "INVALID_INPUT"
        const val INVALID_OPTIONS = "INVALID_OPTIONS"
        const val MISSING_URL = "MISSING_URL"
        const val INVALID_URL_TYPE = "INVALID_URL_TYPE"
        const val INVALID_URL = "INVALID_URL"
        const val MISSING_PATH = "MISSING_PATH"
        const val INVALID_PATH_TYPE = "INVALID_PATH_TYPE"
        const val INVALID_PATH = "INVALID_PATH"
        const val INVALID_HEADERS_TYPE = "INVALID_HEADERS_TYPE"
        const val INVALID_NOTIFICATION_TYPE = "INVALID_NOTIFICATION_TYPE"
        const val INVALID_PARAMETERS_TYPE = "INVALID_PARAMETERS_TYPE"
        const val INVALID_TYPE = "INVALID_TYPE"
        const val MISSING_FIELD = "MISSING_FIELD"
        const val PARAMETERS_NOT_SUPPORTED = "PARAMETERS_NOT_SUPPORTED"

        // File errors
        const val FILE_NOT_FOUND = "FILE_NOT_FOUND"
        const val FILE_NOT_READABLE = "FILE_NOT_READABLE"
        const val FILE_IS_DIRECTORY = "FILE_IS_DIRECTORY"

        // Permission errors
        const val PERMISSION_DENIED = "PERMISSION_DENIED"

        // Upload errors
        const val UPLOAD_FAILED = "UPLOAD_FAILED"
        const val UPLOAD_CANCELLED = "UPLOAD_CANCELLED"
        const val NETWORK_ERROR = "NETWORK_ERROR"

        // Configuration errors
        const val INVALID_TIMEOUT = "INVALID_TIMEOUT"
        const val INVALID_RETRY_COUNT = "INVALID_RETRY_COUNT"

        // General errors
        const val UNKNOWN_ERROR = "UNKNOWN_ERROR"
    }

    // ═══════════════════════════════════════════════════════════
    // Field Names (for options map)
    // ═══════════════════════════════════════════════════════════

    object Fields {
        const val URL = "url"
        const val PATH = "path"
        const val TYPE = "type"
        const val FIELD = "field"
        const val METHOD = "method"
        const val MAX_RETRIES = "maxRetries"
        const val CUSTOM_UPLOAD_ID = "customUploadId"
        const val HEADERS = "headers"
        const val PARAMETERS = "parameters"
        const val NOTIFICATION = "notification"

        // HTTP config fields
        const val FOLLOW_REDIRECTS = "followRedirects"
        const val FOLLOW_SSL_REDIRECTS = "followSslRedirects"
        const val RETRY_ON_CONNECTION_FAILURE = "retryOnConnectionFailure"
        const val CONNECT_TIMEOUT = "connectTimeout"
        const val WRITE_TIMEOUT = "writeTimeout"
        const val READ_TIMEOUT = "readTimeout"

        // Notification fields
        const val ENABLED = "enabled"
        const val NOTIFICATION_CHANNEL = "notificationChannel"
        const val ENABLE_RINGTONE = "enableRingTone"
        const val AUTO_CLEAR = "autoClear"
        const val ON_PROGRESS_TITLE = "onProgressTitle"
        const val ON_PROGRESS_MESSAGE = "onProgressMessage"
        const val ON_COMPLETE_TITLE = "onCompleteTitle"
        const val ON_COMPLETE_MESSAGE = "onCompleteMessage"
        const val ON_ERROR_TITLE = "onErrorTitle"
        const val ON_ERROR_MESSAGE = "onErrorMessage"
        const val ON_CANCELLED_TITLE = "onCancelledTitle"
        const val ON_CANCELLED_MESSAGE = "onCancelledMessage"
    }

    // ═══════════════════════════════════════════════════════════
    // Upload Types
    // ═══════════════════════════════════════════════════════════

    object UploadTypes {
        const val RAW = "raw"
        const val MULTIPART = "multipart"
    }
}
