package com.example.cryptowatch

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.math.BigDecimal
import java.math.MathContext
import java.net.HttpURLConnection
import java.net.URI

enum class Fiat(val code: String, val slug: String) {
    USD("USD", "united-states-dollar"),
    EUR("EUR", "euro"),
    GBP("GBP", "british-pound-sterling")
}

data class Quote(
    val symbol: String,
    val fiat: Fiat,
    val price: BigDecimal,
    val timestamp: Long
)

class CoinCapApi(private val apiKey: String) {
    suspend fun loadQuote(symbol: String, fiat: Fiat): Quote = withContext(Dispatchers.IO) {
        val response = getJson("price/bysymbol/$symbol")
        val usdPrice = response.getJSONArray("data").optString(0).toBigDecimalOrNull()
            ?: throw IOException("CoinCap returned no price")
        val price = if (fiat == Fiat.USD) {
            usdPrice
        } else {
            val rate = getJson("rates/${fiat.slug}").getJSONObject("data")
            val usdPerUnit = rate.getString("rateUsd").toBigDecimalOrNull()
            if (rate.getString("symbol") != fiat.code || usdPerUnit == null || usdPerUnit.signum() <= 0) {
                throw IOException("CoinCap returned an invalid conversion rate")
            }
            usdPrice.divide(usdPerUnit, MathContext.DECIMAL128)
        }
        Quote(symbol, fiat, price, response.getLong("timestamp"))
    }

    private fun getJson(path: String): JSONObject {
        val url = URI("https", "rest.coincap.io", "/v3/$path", null).toURL()
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Authorization", "Bearer $apiKey")
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status !in 200..299) throw HttpError(status)
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use {
                JSONObject(it.readText())
            }
        } finally {
            connection.disconnect()
        }
    }

    class HttpError(val status: Int) : IOException("CoinCap HTTP $status")
}
