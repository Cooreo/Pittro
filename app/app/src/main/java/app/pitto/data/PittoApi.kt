package app.pitto.data

import app.pitto.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface PittoApi {
    /** Pobiera surowy JSON. Adres zawsze absolutny, bazuje na BuildConfig.DATA_BASE_URL. */
    @GET
    suspend fun getRaw(@Url url: String): ResponseBody
}

object ApiFactory {
    fun createApi(): PittoApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("Cache-Control", "no-cache")
                    .build()
                chain.proceed(request)
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.DATA_BASE_URL)
            .client(client)
            .build()
            .create(PittoApi::class.java)
    }
}
