package com.cet6.worddaily.data

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * 每日单词调度器 —— 纯函数，不依赖任何存储。
 *
 * 设计目标：
 * 1. 同一天打开永远是同一个单词：单词下标只是「本机日期」与「锚点」的函数；
 * 2. 跨天自动更新：日期变了，下标自然前进 1；
 * 3. 一个遍历周期内不重复：下标 = (距锚点的天数) mod 词库大小，
 *    连续 1000 天（词库大小）内每个单词恰好出现一次，第 1001 天回到第 1 个词并进入下一轮；
 * 4. 锚点由调用方传入 —— 应用里传「首次安装日期」，所以安装当天看到的就是第 1 个词；
 * 5. 不需要后台任务、不需要推送 —— 只要打开应用（或跨越零点时仍在运行）即可拿到当天单词。
 */
object DailyScheduler {

    /** 距离锚点的天数（锚点之前为负数）。 */
    fun dayIndex(date: LocalDate, anchor: LocalDate): Long =
        ChronoUnit.DAYS.between(anchor, date)

    /** 当天单词在词库中的下标（0 起）。floorMod 保证锚点之前也能得到合法下标。 */
    fun wordIndex(date: LocalDate, anchor: LocalDate, bankSize: Int): Int {
        require(bankSize > 0) { "词库大小必须大于 0" }
        return Math.floorMod(dayIndex(date, anchor), bankSize.toLong()).toInt()
    }

    /** 当前处于第几轮遍历（从 1 开始）。 */
    fun cycleNumber(date: LocalDate, anchor: LocalDate, bankSize: Int): Int {
        require(bankSize > 0) { "词库大小必须大于 0" }
        return Math.floorDiv(dayIndex(date, anchor), bankSize.toLong()).toInt() + 1
    }

    /** 当前单词在本轮中的位置（从 1 开始），用于展示「第 12 / 1000 词」。 */
    fun positionInCycle(date: LocalDate, anchor: LocalDate, bankSize: Int): Int =
        wordIndex(date, anchor, bankSize) + 1

    /** 该日期对应的单词。 */
    fun wordOf(date: LocalDate, anchor: LocalDate, bank: WordBank): Word =
        bank.wordAt(wordIndex(date, anchor, bank.size))

    /** 距离下一个本地零点还有多少毫秒。 */
    fun millisUntilNextMidnight(now: ZonedDateTime): Long {
        val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        return ChronoUnit.MILLIS.between(now, next).coerceAtLeast(0L)
    }
}
