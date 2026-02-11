package com.backgroundupload.http

import com.backgroundupload.utils.Constants

/**
 * Configuration settings for HTTP client.
 *
 * This data class encapsulates all HTTP-related configuration options,
 * making it easy to pass around and modify settings.
 *
 * @property followRedirects Whether to follow HTTP redirects (301, 302, etc.)
 * @property followSslRedirects Whether to follow HTTPS redirects
 * @property retryOnConnectionFailure Whether to retry automatically on connection failures
 * @property connectTimeoutSeconds Maximum time to establish connection (seconds)
 * @property writeTimeoutSeconds Maximum time to send data (seconds)
 * @property readTimeoutSeconds Maximum time to receive response (seconds)
 */
data class HttpConfig(
  val followRedirects: Boolean = Constants.DEFAULT_FOLLOW_REDIRECTS,
  val followSslRedirects: Boolean = Constants.DEFAULT_FOLLOW_SSL_REDIRECTS,
  val retryOnConnectionFailure: Boolean = Constants.DEFAULT_RETRY_ON_CONNECTION_FAILURE,
  val connectTimeoutSeconds: Long = Constants.DEFAULT_CONNECT_TIMEOUT_SECONDS,
  val writeTimeoutSeconds: Long = Constants.DEFAULT_WRITE_TIMEOUT_SECONDS,
  val readTimeoutSeconds: Long = Constants.DEFAULT_READ_TIMEOUT_SECONDS
) {

  /**
   * Validates that all timeout values are positive.
   *
   * @return true if all timeouts are valid, false otherwise
   */
  fun isValid(): Boolean {
    return connectTimeoutSeconds > 0 &&
      writeTimeoutSeconds > 0 &&
      readTimeoutSeconds > 0
  }

  /**
   * Returns a copy of this config with validated timeout values.
   * Ensures all timeouts are at least 1 second.
   *
   * @return HttpConfig with validated timeouts
   */
  fun validated(): HttpConfig {
    return copy(
      connectTimeoutSeconds = connectTimeoutSeconds.coerceAtLeast(1),
      writeTimeoutSeconds = writeTimeoutSeconds.coerceAtLeast(1),
      readTimeoutSeconds = readTimeoutSeconds.coerceAtLeast(1)
    )
  }

  override fun toString(): String {
    return """
            HttpConfig(
              followRedirects=$followRedirects,
              followSslRedirects=$followSslRedirects,
              retryOnConnectionFailure=$retryOnConnectionFailure,
              connectTimeout=${connectTimeoutSeconds}s,
              writeTimeout=${writeTimeoutSeconds}s,
              readTimeout=${readTimeoutSeconds}s
            )
        """.trimIndent()
  }

  companion object {
    /**
     * Creates an HttpConfig from JavaScript options map.
     * Falls back to defaults for any missing values.
     *
     * @param options JavaScript options map (may be null)
     * @return HttpConfig with values from options or defaults
     */
    fun fromOptions(options: com.facebook.react.bridge.ReadableMap?): HttpConfig {
      if (options == null) {
        return HttpConfig() // Use all defaults
      }

      return HttpConfig(
        followRedirects = options.getBooleanOrDefault(
          Constants.Fields.FOLLOW_REDIRECTS,
          Constants.DEFAULT_FOLLOW_REDIRECTS
        ),
        followSslRedirects = options.getBooleanOrDefault(
          Constants.Fields.FOLLOW_SSL_REDIRECTS,
          Constants.DEFAULT_FOLLOW_SSL_REDIRECTS
        ),
        retryOnConnectionFailure = options.getBooleanOrDefault(
          Constants.Fields.RETRY_ON_CONNECTION_FAILURE,
          Constants.DEFAULT_RETRY_ON_CONNECTION_FAILURE
        ),
        connectTimeoutSeconds = options.getIntOrDefault(
          Constants.Fields.CONNECT_TIMEOUT,
          Constants.DEFAULT_CONNECT_TIMEOUT_SECONDS.toInt()
        ).toLong(),
        writeTimeoutSeconds = options.getIntOrDefault(
          Constants.Fields.WRITE_TIMEOUT,
          Constants.DEFAULT_WRITE_TIMEOUT_SECONDS.toInt()
        ).toLong(),
        readTimeoutSeconds = options.getIntOrDefault(
          Constants.Fields.READ_TIMEOUT,
          Constants.DEFAULT_READ_TIMEOUT_SECONDS.toInt()
        ).toLong()
      )
    }
  }
}

/**
 * Extension function to safely get a boolean from ReadableMap with default value.
 */
private fun com.facebook.react.bridge.ReadableMap.getBooleanOrDefault(
  key: String,
  default: Boolean
): Boolean {
  return if (hasKey(key) && getType(key) == com.facebook.react.bridge.ReadableType.Boolean) {
    getBoolean(key)
  } else {
    default
  }
}

/**
 * Extension function to safely get an int from ReadableMap with default value.
 */
private fun com.facebook.react.bridge.ReadableMap.getIntOrDefault(
  key: String,
  default: Int
): Int {
  return if (hasKey(key) && getType(key) == com.facebook.react.bridge.ReadableType.Number) {
    getInt(key)
  } else {
    default
  }
}
