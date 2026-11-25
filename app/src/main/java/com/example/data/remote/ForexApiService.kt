package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ErApiResponse(
    val result: String? = null,
    @Json(name = "base_code") val baseCode: String? = null,
    @Json(name = "time_last_update_unix") val timeLastUpdateUnix: Long? = null,
    val rates: Map<String, Double>? = null,
    @Json(name = "conversion_rates") val conversionRates: Map<String, Double>? = null
)

@JsonClass(generateAdapter = true)
data class FrankfurterLatestResponse(
    val amount: Double? = null,
    val base: String? = null,
    val date: String? = null,
    val rates: Map<String, Double>? = null
)

@JsonClass(generateAdapter = true)
data class FrankfurterSeriesResponse(
    val amount: Double? = null,
    val base: String? = null,
    @Json(name = "start_date") val startDate: String? = null,
    @Json(name = "end_date") val endDate: String? = null,
    val rates: Map<String, Map<String, Double>>? = null
)

interface ErApiRetrofitService {
    @GET("v6/latest/{base}")
    suspend fun getLatest(@Path("base") base: String = "USD"): ErApiResponse

    @GET
    suspend fun getPremiumLatest(@Url fullUrl: String): ErApiResponse
}

interface FrankfurterRetrofitService {
    @GET("latest")
    suspend fun getLatest(@Query("from") base: String = "USD"): FrankfurterLatestResponse

    @GET("{range}")
    suspend fun getTimeSeries(
        @Path(value = "range", encoded = true) dateRange: String,
        @Query("from") from: String,
        @Query("to") to: String
    ): FrankfurterSeriesResponse
}

class ForexRemoteDataSource {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    val erApi: ErApiRetrofitService = Retrofit.Builder()
        .baseUrl(ApiConfig.ER_API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(ErApiRetrofitService::class.java)

    val frankfurter: FrankfurterRetrofitService = Retrofit.Builder()
        .baseUrl(ApiConfig.FRANKFURTER_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(FrankfurterRetrofitService::class.java)

    /**
     * Fetches the open-source fawazahmed0 currency-api JSON (includes 200+ fiat currencies
     * plus precious metals XAU, XAG, XPT, XPD) using OkHttp + Moshi.
     */
    suspend fun fetchFawazUsdRates(): Map<String, Double> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(ApiConfig.FAWAZ_CURRENCY_CDN_URL)
            .get()
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("CDN HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            val mapType = Types.newParameterizedType(
                Map::class.java,
                String::class.java,
                Any::class.java
            )
            val adapter = moshi.adapter<Map<String, Any>>(mapType)
            val root = adapter.fromJson(body) ?: emptyMap()
            @Suppress("UNCHECKED_CAST")
            val usdMap = root["usd"] as? Map<String, Any> ?: emptyMap()
            buildMap {
                put("USD", 1.0)
                usdMap.forEach { (k, v) ->
                    val num = (v as? Number)?.toDouble()
                    if (num != null && num > 0.0) {
                        put(k.uppercase(), num)
                    }
                }
            }
        }
    }
}
