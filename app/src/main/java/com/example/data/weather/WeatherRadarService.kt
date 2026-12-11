package com.example.data.weather

import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET

/**
 * Modular Weather Radar Service abstraction so RainViewer can be cleanly replaced
 * by another commercially licensed radar provider if needed without changing UI code.
 */
interface WeatherRadarService {
    suspend fun fetchRadarMetadata(): Result<RainViewerWeatherMapsDto>
    suspend fun verifyTileReachable(tileUrl: String): Boolean
}

private interface RainViewerMapsApi {
    @GET("public/weather-maps.json")
    suspend fun getWeatherMaps(): RainViewerWeatherMapsDto
}

class RainViewerRadarService(
    baseUrl: String = "https://api.rainviewer.com/",
    private val okHttpClient: OkHttpClient = RetrofitWeatherService.defaultOkHttpClient(),
    private val moshi: Moshi = RetrofitWeatherService.defaultMoshi()
) : WeatherRadarService {

    private val api: RainViewerMapsApi by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RainViewerMapsApi::class.java)
    }

    override suspend fun fetchRadarMetadata(): Result<RainViewerWeatherMapsDto> {
        return withContext(Dispatchers.IO) {
            try {
                val dto = api.getWeatherMaps()
                if (!dto.host.startsWith("https://")) {
                    return@withContext Result.failure(
                        IllegalStateException("RainViewer returned an invalid radar tile host.")
                    )
                }
                Result.success(dto)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    override suspend fun verifyTileReachable(tileUrl: String): Boolean {
        if (!tileUrl.startsWith("https://")) return false
        return withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url(tileUrl)
                    .get()
                    .header("Accept", "image/png,image/*")
                    .build()
                okHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val contentType = resp.header("Content-Type").orEmpty().lowercase()
                    val bytes = resp.body?.bytes() ?: return@use false
                    val isPngHeader = bytes.size >= 8 &&
                        bytes[0] == 0x89.toByte() &&
                        bytes[1] == 0x50.toByte() &&
                        bytes[2] == 0x4E.toByte() &&
                        bytes[3] == 0x47.toByte()
                    contentType.contains("image") && isPngHeader
                }
            } catch (_: Exception) {
                false
            }
        }
    }
}
