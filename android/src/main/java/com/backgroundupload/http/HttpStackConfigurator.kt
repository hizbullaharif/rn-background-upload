package com.backgroundupload.http

import com.backgroundupload.utils.Logger
import net.gotev.uploadservice.UploadServiceConfig
import net.gotev.uploadservice.okhttp.OkHttpStack
import okhttp3.OkHttpClient

/**
 * Configures the HTTP stack for the upload service.
 *
 * This class manages the global HTTP stack used by the upload service library.
 * It ensures that all uploads use a consistently configured HTTP client.
 */
object HttpStackConfigurator {

  /**
   * Configures the upload service to use the specified HTTP configuration.
   *
   * This sets the global HTTP stack that will be used for all subsequent uploads.
   * Should be called before starting any uploads.
   *
   * @param config HTTP configuration to use
   *
   * Visual flow:
   * ```
   * HttpConfig → OkHttpClient → OkHttpStack → Upload Service
   * ```
   */
  fun configure(config: HttpConfig) {
    Logger.entering("configure", "config" to config)

    try {
      // Step 1: Create OkHttp client with configuration
      val okHttpClient = HttpClientFactory.createClient(config)

      // Step 2: Wrap client in OkHttpStack (upload service adapter)
      val httpStack = OkHttpStack(okHttpClient)

      // Step 3: Set as global HTTP stack for upload service
      UploadServiceConfig.httpStack = httpStack

      Logger.i("✓ Upload service HTTP stack configured successfully")

    } catch (e: Exception) {
      Logger.e("Failed to configure HTTP stack", e)
      throw HttpStackConfigurationException(
        "Failed to configure upload service HTTP stack: ${e.message}",
        e
      )
    }

    Logger.exiting("configure")
  }

  /**
   * Configures the upload service with default HTTP settings.
   *
   * Uses:
   * - Connect timeout: 15 seconds
   * - Write timeout: 30 seconds
   * - Read timeout: 30 seconds
   * - Follow redirects: true
   * - Retry on failure: true
   */
  fun configureWithDefaults() {
    Logger.d("Configuring HTTP stack with default settings")
    configure(HttpConfig())
  }

  /**
   * Configures the upload service from JavaScript options.
   *
   * Extracts HTTP configuration from the options map and applies it.
   * Falls back to defaults for any missing configuration.
   *
   * @param options JavaScript options map (may be null)
   *
   * Example JavaScript:
   * ```js
   * {
   *   connectTimeout: 30,
   *   writeTimeout: 60,
   *   readTimeout: 60,
   *   followRedirects: true,
   *   retryOnConnectionFailure: true
   * }
   * ```
   */
  fun configureFromOptions(options: com.facebook.react.bridge.ReadableMap?) {
    Logger.entering("configureFromOptions", "options" to options)

    val config = HttpConfig.fromOptions(options)
    Logger.d("Extracted HTTP config from options: $config")

    configure(config)

    Logger.exiting("configureFromOptions")
  }
}

/**
 * Exception thrown when HTTP stack configuration fails.
 *
 * @param message Error message
 * @param cause Original exception that caused the failure
 */
class HttpStackConfigurationException(
  message: String,
  cause: Throwable? = null
) : Exception(message, cause)
