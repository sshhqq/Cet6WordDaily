package com.cet6.worddaily

import com.cet6.worddaily.data.BankType
import com.cet6.worddaily.data.DailyScheduler
import com.cet6.worddaily.data.WordBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * 针对随包发布的真实词库文件做校验，防止词库被误改后静默劣化。
 * 四级、六级两个词库都要过同一套检查。
 */
class AssetWordBankTest {

    private fun loadBank(type: BankType): WordBank {
        val candidates = listOf(
            File("src/main/assets/${type.assetName}"),
            File("app/src/main/assets/${type.assetName}")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("找不到词库文件：${candidates.joinToString()}")
        return WordBank.parse(file.readText())
    }

    private val banks: List<Pair<BankType, WordBank>> by lazy {
        BankType.entries.map { it to loadBank(it) }
    }

    @Test
    fun `每个词库恰好 1000 个不重复单词`() {
        banks.forEach { (type, bank) ->
            assertEquals("${type.label}词库单词数", 1000, bank.size)
            assertEquals(
                "${type.label}词库存在重复单词",
                1000,
                bank.words.map { it.word.lowercase() }.distinct().size
            )
        }
    }

    @Test
    fun `每个单词字段完整`() {
        banks.forEach { (_, bank) ->
            bank.words.forEach { word ->
                assertTrue("${word.word} 缺少音标", word.phonetic.isNotBlank())
                assertTrue("${word.word} 缺少释义", word.meaning.isNotBlank())
                assertTrue("${word.word} 缺少例句", word.example.isNotBlank())
                assertTrue("${word.word} 缺少例句翻译", word.exampleCn.isNotBlank())
            }
        }
    }

    @Test
    fun `下标与 id 一一对应`() {
        banks.forEach { (_, bank) ->
            bank.words.forEachIndexed { index, word ->
                assertEquals(index, word.id)
            }
        }
    }

    @Test
    fun `整轮遍历覆盖全部 1000 个单词`() {
        val anchor = LocalDate.of(2026, 12, 9)
        banks.forEach { (_, bank) ->
            val seen = (0 until 1000)
                .map { DailyScheduler.wordOf(anchor.plusDays(it.toLong()), anchor, bank).word }
                .toSet()
            assertEquals(1000, seen.size)
        }
    }

    @Test
    fun `锚点当天显示词库第一个单词`() {
        val anchor = LocalDate.of(2026, 12, 9)
        banks.forEach { (_, bank) ->
            assertEquals(bank.words.first().word, DailyScheduler.wordOf(anchor, anchor, bank).word)
        }
    }
}
