package com.cet6.worddaily.data

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * 单词配图地址。
 *
 * 词库 JSON 里有 "img" 字段时直接用它；没有时返回 null，由
 * [resolveWordImageUrl] 联网按单词名搜索一张真实图片。
 * 图片不打包进 App，2000 个词不会因此变大。
 */
fun imageUrlFor(word: Word): String? =
    word.imageUrl?.trim()?.takeIf { it.isNotEmpty() }

/**
 * 解析单词配图直链（IO 线程）。
 *
 * 先看词库自带的 "img"；没有就去 Openverse（开源图片聚合，
 * api.openverse.org）按单词名搜一张真实图片，取第一条结果的直链。
 * Openverse 只收录 CC 协议 / 公共领域图片，且这里用
 * license_type=all-cc 限定为 CC 协议图片，版权来源明确，
 * 不使用版权不明的随机图站。搜不到或网络失败返回 null，
 * 界面显示「暂无图片」。
 */
suspend fun resolveWordImageUrl(word: Word): String? {
    imageUrlFor(word)?.let { return it }
    return withContext(Dispatchers.IO) {
        try {
            val keyword = URLEncoder.encode(word.word.lowercase(), "UTF-8")
            val apiUrl = URL(
                "https://api.openverse.org/v1/images/?q=$keyword&page_size=1&license_type=all-cc"
            )
            val connection = apiUrl.openConnection() as HttpURLConnection
            connection.connectTimeout = 8000
            connection.readTimeout = 8000
            connection.setRequestProperty("User-Agent", "Cet6WordDaily/1.2.0")
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val text = connection.inputStream.bufferedReader().use { it.readText() }
                val results = JSONObject(text).optJSONArray("results") ?: return@withContext null
                if (results.length() == 0) return@withContext null
                results.getJSONObject(0).optString("url").takeIf { it.isNotBlank() }
            } finally {
                connection.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }
}
