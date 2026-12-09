package com.cet6.worddaily.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException

/**
 * 内置六级词库（assets/cet6_words.json）。
 *
 * 词库是一个不可变列表，下标即单词 id。加载只在进程内做一次并缓存。
 */
class WordBank private constructor(val words: List<Word>) {

    val size: Int get() = words.size

    fun wordAt(index: Int): Word = words[index]

    companion object {
        const val ASSET_NAME = "cet6_words.json"

        /**
         * 解析词库 JSON。字段名保持极简：w 单词 / p 音标 / m 释义 / e 例句 / c 例句翻译。
         * id 直接取数组下标，保证「同一词库版本下 id 与单词一一对应」。
         */
        @Throws(JSONException::class)
        fun parse(json: String): WordBank {
            val array = JSONArray(json)
            val list = ArrayList<Word>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val word = obj.getString("w").trim()
                require(word.isNotEmpty()) { "第 $i 项单词为空" }
                list.add(
                    Word(
                        id = i,
                        word = word,
                        phonetic = obj.optString("p"),
                        meaning = obj.getString("m"),
                        example = obj.getString("e"),
                        exampleCn = obj.optString("c")
                    )
                )
            }
            require(list.isNotEmpty()) { "词库为空" }
            require(list.map { it.word.lowercase() }.distinct().size == list.size) {
                "词库中存在重复单词"
            }
            return WordBank(list)
        }

        /** 从 assets 读取词库（IO 线程）。 */
        suspend fun load(context: Context): WordBank = withContext(Dispatchers.IO) {
            val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
            parse(text)
        }
    }
}
