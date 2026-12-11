package com.cet6.worddaily

import com.cet6.worddaily.data.BankType
import com.cet6.worddaily.data.ConcreteWords
import com.cet6.worddaily.data.WordBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 具象词表校验：只有含义能直接用照片表现的词才配图，
 * 抽象词绝不能出现在表里（否则首页会搜出一张意思对不上的图）。
 */
class ConcreteWordsTest {

    private fun loadSet(): Set<String> {
        val candidates = listOf(
            File("src/main/assets/concrete_words.json"),
            File("app/src/main/assets/concrete_words.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("找不到具象词表：${candidates.joinToString()}")
        return ConcreteWords.parse(file.readText())
    }

    private fun loadBank(type: BankType): WordBank {
        val candidates = listOf(
            File("src/main/assets/${type.assetName}"),
            File("app/src/main/assets/${type.assetName}")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("找不到词库文件：${candidates.joinToString()}")
        return WordBank.parse(file.readText())
    }

    @Test
    fun `具象词共 207 个，四级 124 个，六级 86 个`() {
        val set = loadSet()
        assertEquals(207, set.size)
        val cet4 = loadBank(BankType.CET4).words.map { it.word.lowercase() }.toSet()
        val cet6 = loadBank(BankType.CET6).words.map { it.word.lowercase() }.toSet()
        assertEquals(124, set.intersect(cet4).size)
        assertEquals(86, set.intersect(cet6).size)
    }

    @Test
    fun `抽象词不在表里`() {
        val set = loadSet()
        listOf("ability", "however", "freedom", "success", "important", "quickly", "abandon").forEach {
            assertFalse("抽象词 $it 不应配图", set.contains(it))
        }
    }

    @Test
    fun `表里每个词都在词库中，且全小写无重复`() {
        val set = loadSet()
        val allWords = BankType.entries
            .flatMap { loadBank(it).words.map { w -> w.word.lowercase() } }
            .toSet()
        set.forEach { assertTrue("具象词 $it 不在词库中", allWords.contains(it)) }
        assertEquals(set.size, set.distinct().size)
        assertTrue(set.all { it == it.lowercase() })
    }

    @Test
    fun `parse 能解析词表`() {
        val set = ConcreteWords.parse("""["apple", "Book", "  dog  "]""")
        assertEquals(setOf("apple", "book", "dog"), set)
    }
}
