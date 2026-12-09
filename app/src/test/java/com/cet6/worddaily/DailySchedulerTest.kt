package com.cet6.worddaily

import com.cet6.worddaily.data.DailyScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class DailySchedulerTest {

    private val bankSize = 1000
    private val anchor = LocalDate.of(2026, 12, 9)

    @Test
    fun `安装当天是第 1 个词`() {
        assertEquals(0, DailyScheduler.wordIndex(anchor, anchor, bankSize))
        assertEquals(1, DailyScheduler.positionInCycle(anchor, anchor, bankSize))
        assertEquals(1, DailyScheduler.cycleNumber(anchor, anchor, bankSize))
    }

    @Test
    fun `同一天永远得到同一个单词`() {
        val date = anchor.plusDays(37)
        val first = DailyScheduler.wordIndex(date, anchor, bankSize)
        repeat(50) {
            assertEquals(first, DailyScheduler.wordIndex(date, anchor, bankSize))
        }
    }

    @Test
    fun `跨天自动前进一个单词`() {
        val date = anchor.plusDays(37)
        val today = DailyScheduler.wordIndex(date, anchor, bankSize)
        val tomorrow = DailyScheduler.wordIndex(date.plusDays(1), anchor, bankSize)
        assertEquals((today + 1) % bankSize, tomorrow)
    }

    @Test
    fun `一个遍历周期内不重复`() {
        val indices = (0 until bankSize).map {
            DailyScheduler.wordIndex(anchor.plusDays(it.toLong()), anchor, bankSize)
        }
        assertEquals(bankSize, indices.toSet().size)
        assertEquals((0 until bankSize).toSet(), indices.toSet())
    }

    @Test
    fun `走完一轮后回到第一个词并进入下一轮`() {
        val nextCycle = anchor.plusDays(bankSize.toLong())
        assertEquals(0, DailyScheduler.wordIndex(nextCycle, anchor, bankSize))
        assertEquals(2, DailyScheduler.cycleNumber(nextCycle, anchor, bankSize))
        assertEquals(1, DailyScheduler.positionInCycle(nextCycle, anchor, bankSize))
    }

    @Test
    fun `锚点之前的日期也能得到合法下标`() {
        val before = anchor.minusDays(1)
        val index = DailyScheduler.wordIndex(before, anchor, bankSize)
        assertTrue(index in 0 until bankSize)
        assertEquals(bankSize - 1, index)
    }

    @Test
    fun `距离零点的时间落在一天之内`() {
        val now = ZonedDateTime.of(2026, 12, 9, 23, 30, 0, 0, ZoneId.of("Asia/Shanghai"))
        val millis = DailyScheduler.millisUntilNextMidnight(now)
        assertEquals(30 * 60 * 1000L, millis)

        val morning = ZonedDateTime.of(2026, 12, 9, 8, 0, 0, 0, ZoneId.of("Asia/Shanghai"))
        assertEquals(16 * 60 * 60 * 1000L, DailyScheduler.millisUntilNextMidnight(morning))
    }
}
