package com.payent.delivery.core.common

import com.payent.delivery.BuildConfig

object AppConstants {
    const val DEFAULT_BASE_URL: String = BuildConfig.BASE_URL
    const val NETWORK_TIMEOUT_SECONDS: Long = 30L
    const val PREFS_SESSION_NAME: String = "payent_delivery_session"

    // Configuration Placeholder Info (Server Root)
    const val DEV_BASE_URL_EXAMPLE: String = "http://10.0.2.2:8001/"
    const val STAGING_BASE_URL_EXAMPLE: String = "https://staging-api.payent.in/"
    const val PROD_BASE_URL_EXAMPLE: String = "https://api.payent.in/"
}
