package com.cet6.worddaily.data

import com.cet6.worddaily.data.local.StudyRecord
import java.time.LocalDate

/**
 * 历史记录条目：某一天学的是哪个词、标记成了什么状态。
 */
data class HistoryItem(
    val date: LocalDate,
    val word: Word,
    val status: StudyStatus
)

/**
 * 根据「词库 + 起始日期 + 今天 + 已保存的标记」拼出历史列表。
 *
 * 历史记录不需要落库：每天的单词由 [DailyScheduler] 确定性算出，
 * 数据库只保存用户打的标记。因此即使数据库为空，也能回放从安装那天起的全部单词。
 *
 * [startDate] 同时承担两个角色：历史回放的起点，以及调度锚点（安装当天 = 第 1 个词）。
 */
object HistoryBuilder {

    /** 最多回放的天数（一个词库遍历周期）。 */
    const val MAX_DAYS = 1000

    fun build(
        bank: WordBank,
        startDate: LocalDate,
        today: LocalDate,
        records: Map<Int, StudyRecord>
    ): List<HistoryItem> {
        val start = minOf(startDate, today)
        val earliest = today.minusDays((MAX_DAYS - 1).toLong())
        val from = maxOf(start, earliest)
        val result = ArrayList<HistoryItem>()
        var date = today
        while (!date.isBefore(from)) {
            val word = DailyScheduler.wordOf(date, startDate, bank)
            result.add(
                HistoryItem(
                    date = date,
                    word = word,
                    status = records[word.id]?.studyStatus ?: StudyStatus.UNMARKED
                )
            )
            date = date.minusDays(1)
        }
        return result
    }
}
