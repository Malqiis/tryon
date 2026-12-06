package com.fyp.artryon

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object Api {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Fetch the clothes catalog. [category] = "top" | "bottom" | "dress" | null for all. */
    suspend fun fetchClothes(category: String? = null): List<Cloth> = withContext(Dispatchers.IO) {
        val url = BuildConfig.API_BASE + "api/clothes.php" +
            if (category != null) "?category=$category" else ""

        client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) error("Server returned HTTP ${resp.code}")
            val body = resp.body?.string() ?: error("Empty response")
            val arr = JSONObject(body).getJSONArray("clothes")

            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Cloth(
                    id = o.getInt("id"),
                    name = o.getString("name"),
                    category = o.getString("category"),
                    imageUrl = o.getString("image_url"),
                    widthScale = o.getDouble("width_scale").toFloat(),
                    topExtend = o.getDouble("top_extend").toFloat(),
                    bottomExtend = o.getDouble("bottom_extend").toFloat(),
                )
            }
        }
    }
}
