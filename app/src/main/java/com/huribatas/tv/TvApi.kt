package com.huribatas.tv

import android.content.Context
import android.content.SharedPreferences
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

object TvApi {
    private const val BASE = "http://tv.techjail.net"
    const val CHANNELS_PAGE = "$BASE/v9x9/"
    const val GETLINK = "$BASE/huritv9/getlink.php"

    const val UA = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) " +
            "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
    const val REFERER = "$BASE/v9x9/"

    val client: OkHttpClient by lazy {
        val trustManager = object : X509TrustManager {
            override fun checkClientTrusted(c: Array<X509Certificate>?, a: String?) {}
            override fun checkServerTrusted(c: Array<X509Certificate>?, a: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        }
        val sslCtx = SSLContext.getInstance("TLS").apply {
            init(null, arrayOf(trustManager), java.security.SecureRandom())
        }
        OkHttpClient.Builder()
            .sslSocketFactory(sslCtx.socketFactory, trustManager)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun fetchHtml(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Referer", REFERER)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw RuntimeException("HTTP ${resp.code}")
            return resp.body?.string() ?: throw RuntimeException("empty body")
        }
    }

    fun parseChannels(html: String): List<Channel> {
        val pattern = Regex(
            """data-id="(\d+)"\s+class="channels"\s+data-name="[^"]*">\s*<img\s+src="([^"]+)">\s*<span>([^<]+)</span>""",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )
        return pattern.findAll(html).map { m ->
            val name = m.groupValues[3].trim()
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
            Channel(
                id = m.groupValues[1],
                logo = m.groupValues[2],
                name = name,
                category = Category.classify(name)
            )
        }.toList()
    }

    fun loadChannels(): List<Channel> = parseChannels(fetchHtml(CHANNELS_PAGE))

    fun getStreamUrl(channelId: String): String {
        val url = "$GETLINK?vv=1&CHID=$channelId"
        val response = fetchHtml(url).trim()
        if (!response.startsWith("http")) throw RuntimeException("Bad stream URL: $response")
        return response
    }
}

/** Persistent favorites + last-watched memory */
object Prefs {
    private const val FILE = "huribatas_prefs"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_LAST_CHANNEL = "last_channel_id"

    private fun sp(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun getFavorites(ctx: Context): Set<String> =
        sp(ctx).getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()

    fun isFavorite(ctx: Context, channelId: String): Boolean =
        getFavorites(ctx).contains(channelId)

    fun toggleFavorite(ctx: Context, channelId: String): Boolean {
        val current = getFavorites(ctx).toMutableSet()
        val nowFav = if (current.contains(channelId)) {
            current.remove(channelId); false
        } else {
            current.add(channelId); true
        }
        sp(ctx).edit().putStringSet(KEY_FAVORITES, current).apply()
        return nowFav
    }

    fun setLastChannel(ctx: Context, channelId: String) {
        sp(ctx).edit().putString(KEY_LAST_CHANNEL, channelId).apply()
    }

    fun getLastChannel(ctx: Context): String? =
        sp(ctx).getString(KEY_LAST_CHANNEL, null)
}
