package com.example.mvvmdemo

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class QuoteApi {
    class ApiError(message: String) : Exception(message)

    suspend fun load(crypto: String, fiat: String): String = withContext(Dispatchers.IO) {
        val uri = Uri.parse("https://min-api.cryptocompare.com/data/price").buildUpon()
            .appendQueryParameter("fsym", crypto)
            .appendQueryParameter("tsyms", fiat)
        if (BuildConfig.COINDESK_API_KEY.isNotEmpty()) {
            uri.appendQueryParameter("api_key", BuildConfig.COINDESK_API_KEY)
        }

        val connection = URL(uri.build().toString()).openConnection() as HttpURLConnection
        connection.connectTimeout = 12_000
        connection.readTimeout = 12_000
        try {
            when (connection.responseCode) {
                200 -> Unit
                401, 403 -> throw ApiError("CoinDesk отклонил запрос. Проверьте ключ API.")
                429 -> throw ApiError("Слишком много запросов. Увеличьте интервал таймера.")
                else -> throw ApiError("CoinDesk временно не отвечает.")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val result = JSONObject(body)
            val message = result.optString("Message")
            if (message.contains("rate limit", ignoreCase = true)) {
                throw ApiError("Лимит CoinDesk исчерпан. Дождитесь сброса или замените ключ.")
            }
            if (result.optString("Response").equals("Error", ignoreCase = true) &&
                message.contains("api key", ignoreCase = true)
            ) {
                throw ApiError("CoinDesk отклонил запрос. Проверьте ключ API.")
            }
            val value = result.optString(fiat).toBigDecimalOrNull()
                ?: throw ApiError("CoinDesk не вернул котировку для этой пары.")
            value.stripTrailingZeros().toPlainString()
        } finally {
            connection.disconnect()
        }
    }
}
