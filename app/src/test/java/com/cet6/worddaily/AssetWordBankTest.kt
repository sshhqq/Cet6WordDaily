package com.cet6.worddaily

import com.cet6.worddaily.data.DailyScheduler
import com.cet6.worddaily.data.WordBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * 针对随包发布的真实词库文件做校验，防止词库被误改后静默劣化。
 */
class AssetWordBankTest {

    private val bank: WordBank by lazy {
        val candidates = listOf(
            File("src/main/assets/${WordBank.ASSET_NAME}"),
            File("app/src/main/assets/${WordBank.ASSET_NAME}")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("找不到词库文件：${candidates.joinToString()}")
        WordBank.parse(file.readText())
    }

    @Test
    fun `词库恰好 1000 个不重复单词`() {
        assertEquals(1000, bank.size)
        assertEquals(1000, bank.words.map { it.word.lowercase() }.distinct().size)
    }

    @Test
    fun `每个单词字段完整`() {
        bank.words.forEach { word ->
            assertTrue("${word.word} 缺少音标", word.phonetic.isNotBlank())
            assertTrue("${word.word} 缺少释义", word.meaning.isNotBlank())
            assertTrue("${word.word} 缺少例句", word.example.isNotBlank())
            assertTrue("${word.word} 缺少例句翻译", word.exampleCn.isNotBlank())
        }
    }

    @Test
    fun `下标与 id 一一对应`() {
        bank.words.forEachIndexed { index, word ->
            assertEquals(index, word.id)
        }
    }

    @Test
    fun `整轮遍历覆盖全部 1000 个单词`() {
        val anchor = LocalDate.of(2026, 12, 9)
        val seen = (0 until 1000)
            .map { DailyScheduler.wordOf(anchor.plusDays(it.toLong()), anchor, bank).word }
            .toSet()
        assertEquals(1000, seen.size)
    }

    @Test
    fun `安装当天显示词库第一个单词`() {
        val anchor = LocalDate.of(2026, 12, 9)
        assertEquals(bank.words.first().word, DailyScheduler.wordOf(anchor, anchor, bank).word)
    }
}
