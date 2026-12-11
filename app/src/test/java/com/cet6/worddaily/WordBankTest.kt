package com.cet6.worddaily

import com.cet6.worddaily.data.HistoryBuilder
import com.cet6.worddaily.data.imageUrlFor
import com.cet6.worddaily.data.StudyStatus
import com.cet6.worddaily.data.WordBank
import com.cet6.worddaily.data.local.StudyRecord
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WordBankTest {

    private val json = """
        [
          {"w":"abandon","p":"/əˈbændən/","m":"v.放弃；遗弃","e":"They abandoned the car.","c":"他们弃车而去。","img":"https://example.com/abandon.jpg"},
          {"w":"benign","p":"/bɪˈnaɪn/","m":"adj.良性的；和蔼的","e":"The tumor is benign.","c":"肿瘤是良性的。"},
          {"w":"compile","p":"/kəmˈpaɪl/","m":"v.汇编；编纂","e":"She compiled the data.","c":"她汇总了数据。"}
        ]
    """.trimIndent()

    @Test
    fun `解析词库并按顺序分配 id`() {
        val bank = WordBank.parse(json)
        assertEquals(3, bank.size)
        assertEquals("abandon", bank.wordAt(0).word)
        assertEquals(0, bank.wordAt(0).id)
        assertEquals("/bɪˈnaɪn/", bank.wordAt(1).phonetic)
        assertEquals("v.汇编；编纂", bank.wordAt(2).meaning)
        assertEquals("They abandoned the car.", bank.wordAt(0).example)
        assertEquals("他们弃车而去。", bank.wordAt(0).exampleCn)
        assertEquals("https://example.com/abandon.jpg", bank.wordAt(0).imageUrl)
        assertEquals(null, bank.wordAt(1).imageUrl)
    }

    @Test
    fun `有 img 用 img，没有 img 返回 null 走联网搜索`() {
        val bank = WordBank.parse(json)
        assertEquals("https://example.com/abandon.jpg", imageUrlFor(bank.wordAt(0)))
        assertEquals(null, imageUrlFor(bank.wordAt(1)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `拒绝重复单词`() {
        WordBank.parse(
            """[{"w":"abandon","p":"","m":"m","e":"e","c":"c"},
                 {"w":"Abandon","p":"","m":"m","e":"e","c":"c"}]"""
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `拒绝空词库`() {
        WordBank.parse("[]")
    }
}

class HistoryBuilderTest {

    private val bank = WordBank.parse(
        """[
            {"w":"w0","p":"","m":"m0","e":"e0","c":"c0"},
            {"w":"w1","p":"","m":"m1","e":"e1","c":"c1"},
            {"w":"w2","p":"","m":"m2","e":"e2","c":"c2"},
            {"w":"w3","p":"","m":"m3","e":"e3","c":"c3"}
        ]"""
    )

    @Test
    fun `历史按日期倒序回放并带上标记`() {
        val today = LocalDate.of(2026, 12, 9)
        val install = today.minusDays(2)
        val records = mapOf(
            bank.wordAt(0).id to StudyRecord("CET6", 0, "2026-12-07", StudyStatus.MASTERED.code, 0L)
        )

        val items = HistoryBuilder.build(bank, install, today, records)

        assertEquals(3, items.size)
        assertEquals(today, items[0].date)
        assertEquals(install, items[2].date)
        assertEquals(StudyStatus.UNMARKED, items[0].status)
        assertEquals(StudyStatus.MASTERED, items[2].status)
    }

    @Test
    fun `安装当天只有一条记录且是词库第一个单词`() {
        val today = LocalDate.of(2026, 12, 9)
        val items = HistoryBuilder.build(bank, today, today, emptyMap())
        assertEquals(1, items.size)
        assertEquals(bank.wordAt(0).word, items[0].word.word)
    }

    @Test
    fun `最多回放一个周期`() {
        val today = LocalDate.of(2026, 12, 9)
        val install = today.minusDays(5000)
        val items = HistoryBuilder.build(bank, install, today, emptyMap())
        assertEquals(HistoryBuilder.MAX_DAYS, items.size)
    }
}
