package com.cet6.worddaily.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException

/**
 * 词库类型：四级 / 六级。
 *
 * [name]（CET4 / CET6）会写入学习记录和 SharedPreferences，不要随意改名。
 */
enum class BankType(val assetName: String, val label: String) {
    CET4("cet4_words.json", "四级"),
    CET6("cet6_words.json", "六级");

    companion object {
        fun fromName(name: String?): BankType =
            entries.firstOrNull { it.name == name } ?: CET6
    }
}

/**
 * 内置词库（assets/cet4_words.json / assets/cet6_words.json）。
 *
 * 词库是一个不可变列表，下标即单词 id。加载只在进程内做一次并缓存。
 */
class WordBank private constructor(val words: List<Word>) {

    val size: Int get() = words.size

    fun wordAt(index: Int): Word = words[index]

    companion object {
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
                        exampleCn = obj.optString("c"),
                        imageUrl = obj.optString("img").takeIf { it.isNotBlank() }
                    )
                )
            }
            require(list.isNotEmpty()) { "词库为空" }
            require(list.map { it.word.lowercase() }.distinct().size == list.size) {
                "词库中存在重复单词"
            }
            return WordBank(list)
        }

        /** 从 assets 读取指定词库（IO 线程）。 */
        suspend fun load(context: Context, type: BankType): WordBank = withContext(Dispatchers.IO) {
            val text = context.assets.open(type.assetName).bufferedReader().use { it.readText() }
            parse(text)
        }
    }
}
