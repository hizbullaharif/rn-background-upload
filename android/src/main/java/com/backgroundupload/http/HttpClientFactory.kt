package com.backgroundupload.http

import com.backgroundupload.utils.Logger
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * Factory for creating configured OkHttp clients.
 *
 * This factory centralizes the creation of HTTP clients with specific
 * configurations, ensuring consistency across the application.
 */
object HttpClientFactory {

  /**
   * Creates an OkHttpClient with the specified configuration.
   *
   * @param config HTTP configuration settings
   * @return Configured OkHttpClient instance
   *
   * Example:
   * ```
   * val config = HttpConfig(
   *   connectTimeoutSeconds = 30,
   *   followRedirects = true
   * )
   * val client = HttpClientFactory.createClient(config)
   * ```
   */
  fun createClient(config: HttpConfig): OkHttpClient {
    Logger.d("Creating OkHttpClient with config: $config")

    // Validate config before creating client
    val validatedConfig = config.validated()

    if (!config.isValid()) {
      Logger.w("Config had invalid values, using validated config: $validatedConfig")
    }

    return OkHttpClient.Builder()
      .followRedirects(validatedConfig.followRedirects)
      .followSslRedirects(validatedConfig.followSslRedirects)
      .retryOnConnectionFailure(validatedConfig.retryOnConnectionFailure)
      .connectTimeout(validatedConfig.connectTimeoutSeconds, TimeUnit.SECONDS)
      .writeTimeout(validatedConfig.writeTimeoutSeconds, TimeUnit.SECONDS)
      .readTimeout(validatedConfig.readTimeoutSeconds, TimeUnit.SECONDS)
      .cache(null) // Disable caching for uploads
      .build()
      .also {
        Logger.d("✓ OkHttpClient created successfully")
        logClientConfiguration(validatedConfig)
      }
  }

  /**
   * Creates a default OkHttpClient with standard settings.
   *
   * @return OkHttpClient with default configuration
   */
  fun createDefaultClient(): OkHttpClient {
    Logger.d("Creating default OkHttpClient")
    return createClient(HttpConfig())
  }

  /**
   * Logs the HTTP client configuration for debugging.
   * Only logs in debug builds.
   *
   * @param config The configuration to log
   */
  private fun logClientConfiguration(config: HttpConfig) {
    Logger.d("""
            |HTTP Client Configuration:
            |  Follow Redirects: ${config.followRedirects}
            |  Follow SSL Redirects: ${config.followSslRedirects}
            |  Retry on Failure: ${config.retryOnConnectionFailure}
            |  Connect Timeout: ${config.connectTimeoutSeconds}s
            |  Write Timeout: ${config.writeTimeoutSeconds}s
            |  Read Timeout: ${config.readTimeoutSeconds}s
            |  Cache: Disabled
        """.trimMargin())
  }
}
