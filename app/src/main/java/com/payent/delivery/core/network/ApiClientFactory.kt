package com.payent.delivery.core.network

import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import com.payent.delivery.BuildConfig
import com.payent.delivery.core.common.AppConstants
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object ApiClientFactory {

    private class BooleanTypeAdapter : TypeAdapter<Boolean>() {
        override fun write(out: JsonWriter, value: Boolean?) {
            if (value == null) {
                out.nullValue()
            } else {
                out.value(value)
            }
        }

        override fun read(reader: JsonReader): Boolean {
            return when (reader.peek()) {
                JsonToken.BOOLEAN -> reader.nextBoolean()
                JsonToken.NUMBER -> reader.nextInt() != 0
                JsonToken.STRING -> {
                    val str = reader.nextString().trim()
                    str.equals("true", ignoreCase = true) || str == "1"
                }
                JsonToken.NULL -> {
                    reader.nextNull()
                    false
                }
                else -> {
                    reader.skipValue()
                    false
                }
            }
        }
    }

    private class HostFallbackInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val originalRequest = chain.request()
            val host = originalRequest.url.host

            // Only apply host fallback in debug mode on local development IPs
            if (!BuildConfig.DEBUG || (host != "10.0.2.2" && host != "127.0.0.1" && host != "localhost")) {
                return chain.proceed(originalRequest)
            }

            // Candidates to try if initial host connection drops or times out
            val fallbackHosts = if (host == "10.0.2.2") {
                listOf("127.0.0.1", "192.168.1.3")
            } else {
                listOf("10.0.2.2", "192.168.1.3")
            }

            try {
                return chain.proceed(originalRequest)
            } catch (e: IOException) {
                var lastException: IOException = e
                for (fallbackHost in fallbackHosts) {
                    try {
                        val newUrl = originalRequest.url.newBuilder().host(fallbackHost).build()
                        val newRequest = originalRequest.newBuilder().url(newUrl).build()
                        return chain.proceed(newRequest)
                    } catch (fallbackEx: IOException) {
                        lastException = fallbackEx
                    }
                }
                throw lastException
            }
        }
    }

    fun createOkHttpClient(tokenProvider: () -> String?): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(AppConstants.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(AppConstants.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(HostFallbackInterceptor())
            .addInterceptor(AuthInterceptor(tokenProvider))

        if (BuildConfig.DEBUG) {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
            builder.addInterceptor(loggingInterceptor)
        }

        return builder.build()
    }

    fun createRetrofit(
        baseUrl: String = AppConstants.DEFAULT_BASE_URL,
        okHttpClient: OkHttpClient
    ): Retrofit {
        val safeBaseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val gson = GsonBuilder()
            .registerTypeAdapter(Boolean::class.java, BooleanTypeAdapter())
            .registerTypeAdapter(Boolean::class.javaObjectType, BooleanTypeAdapter())
            .create()

        return Retrofit.Builder()
            .baseUrl(safeBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    inline fun <reified T> createApiService(retrofit: Retrofit): T {
        return retrofit.create(T::class.java)
    }
}
