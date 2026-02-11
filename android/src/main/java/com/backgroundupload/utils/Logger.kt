package com.backgroundupload.utils

import android.util.Log
import com.backgroundupload.BuildConfig

/**
 * Centralized logging utility for the Background Upload module.
 *
 * Provides consistent logging with automatic tag management and debug mode checking.
 * In production builds, debug and verbose logs are automatically disabled.
 */
object Logger {

    private const val TAG = Constants.LOG_TAG

    /**
     * Whether debug logging is enabled.
     * Automatically disabled in release builds.
     */
    private val isDebugEnabled: Boolean
        get() = BuildConfig.DEBUG

    /**
     * Log a verbose message.
     * Only logs in debug builds.
     *
     * @param message The message to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun v(message: String, tag: String = TAG) {
        if (isDebugEnabled) {
            Log.v(tag, message)
        }
    }

    /**
     * Log a debug message.
     * Only logs in debug builds.
     *
     * @param message The message to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun d(message: String, tag: String = TAG) {
        if (isDebugEnabled) {
            Log.d(tag, message)
        }
    }

    /**
     * Log an info message.
     * Logs in both debug and release builds.
     *
     * @param message The message to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun i(message: String, tag: String = TAG) {
        Log.i(tag, message)
    }

    /**
     * Log a warning message.
     * Logs in both debug and release builds.
     *
     * @param message The message to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun w(message: String, tag: String = TAG) {
        Log.w(tag, message)
    }

    /**
     * Log a warning message with throwable.
     * Logs in both debug and release builds.
     *
     * @param message The message to log
     * @param throwable The exception to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun w(message: String, throwable: Throwable, tag: String = TAG) {
        Log.w(tag, message, throwable)
    }

    /**
     * Log an error message.
     * Logs in both debug and release builds.
     *
     * @param message The message to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun e(message: String, tag: String = TAG) {
        Log.e(tag, message)
    }

    /**
     * Log an error message with throwable.
     * Logs in both debug and release builds.
     *
     * @param message The message to log
     * @param throwable The exception to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun e(message: String, throwable: Throwable, tag: String = TAG) {
        Log.e(tag, message, throwable)
    }

    /**
     * Log a What a Terrible Failure (WTF) message.
     * These are serious errors that should never happen.
     * Logs in both debug and release builds.
     *
     * @param message The message to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun wtf(message: String, tag: String = TAG) {
        Log.wtf(tag, message)
    }

    /**
     * Log a What a Terrible Failure (WTF) message with throwable.
     * These are serious errors that should never happen.
     * Logs in both debug and release builds.
     *
     * @param message The message to log
     * @param throwable The exception to log
     * @param tag Optional custom tag (defaults to module tag)
     */
    fun wtf(message: String, throwable: Throwable, tag: String = TAG) {
        Log.wtf(tag, message, throwable)
    }

    // ═══════════════════════════════════════════════════════════
    // Convenience methods for common logging patterns
    // ═══════════════════════════════════════════════════════════

    /**
     * Log method entry (debug only).
     * Useful for tracing execution flow.
     *
     * @param methodName Name of the method being entered
     * @param params Optional parameters to log
     */
    fun entering(methodName: String, vararg params: Pair<String, Any?>) {
        if (isDebugEnabled) {
            val paramsString = if (params.isEmpty()) {
                ""
            } else {
                " with " + params.joinToString(", ") { "${it.first}=${it.second}" }
            }
            d("→ Entering $methodName$paramsString")
        }
    }

    /**
     * Log method exit (debug only).
     * Useful for tracing execution flow.
     *
     * @param methodName Name of the method being exited
     * @param result Optional result to log
     */
    fun exiting(methodName: String, result: Any? = null) {
        if (isDebugEnabled) {
            val resultString = result?.let { " with result: $it" } ?: ""
            d("← Exiting $methodName$resultString")
        }
    }

    /**
     * Log a validation success (debug only).
     *
     * @param field Field that was validated
     * @param value Value that passed validation
     */
    fun validationSuccess(field: String, value: Any?) {
        if (isDebugEnabled) {
            d("✓ Validation passed: $field = $value")
        }
    }

    /**
     * Log a validation failure.
     *
     * @param field Field that failed validation
     * @param reason Reason for failure
     */
    fun validationFailure(field: String, reason: String) {
        w("✗ Validation failed: $field - $reason")
    }

    /**
     * Log an upload event.
     *
     * @param uploadId Upload identifier
     * @param event Event description
     */
    fun uploadEvent(uploadId: String, event: String) {
        i("📤 Upload[$uploadId]: $event")
    }

    /**
     * Log upload progress (debug only).
     *
     * @param uploadId Upload identifier
     * @param progress Progress percentage (0-100)
     * @param bytesUploaded Bytes uploaded so far
     * @param totalBytes Total bytes to upload
     */
    fun uploadProgress(uploadId: String, progress: Int, bytesUploaded: Long, totalBytes: Long) {
        if (isDebugEnabled) {
            d("📊 Upload[$uploadId]: $progress% ($bytesUploaded / $totalBytes bytes)")
        }
    }
}

