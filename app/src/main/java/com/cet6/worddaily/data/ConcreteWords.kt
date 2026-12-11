package com.cet6.worddaily.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

/**
 * 具象词表（assets/concrete_words.json）。
 *
 * 只有列在这里的单词才配图：含义能直接用一张照片表现的
 * 具体事物（实物、动物、植物、地点、身体部位、可见动作等）。
 * 抽象词（能力、概念、关系、语法词等）不在表里，首页不显示
 * 配图框——宁可没有图，也不放一张意思对不上的图。
 * 表只在启动后加载一次并缓存在内存里。
 */
object ConcreteWords {

    @Volatile
    private var cached: Set<String>? = null

    /** 从 assets 加载具象词表（IO 线程），结果缓存，重复调用直接返回。 */
    suspend fun load(context: Context): Set<String> {
        cached?.let { return it }
        val loaded = withContext(Dispatchers.IO) {
            val text = context.assets.open("concrete_words.json").bufferedReader().use { it.readText() }
            parse(text)
        }
        cached = loaded
        return loaded
    }

    /** 解析具象词表 JSON（纯函数，可单元测试）。 */
    fun parse(json: String): Set<String> {
        val array = JSONArray(json)
        val out = HashSet<String>(array.length())
        for (i in 0 until array.length()) {
            val word = array.getString(i).trim().lowercase()
            if (word.isNotEmpty()) out.add(word)
        }
        return out
    }

    /** 词表已加载且包含该单词时才配图；未加载或抽象词返回 false。 */
    fun isConcrete(word: String): Boolean =
        cached?.contains(word.lowercase()) == true
}
