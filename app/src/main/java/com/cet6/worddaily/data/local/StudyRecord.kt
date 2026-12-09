package com.cet6.worddaily.data.local

import androidx.room.Entity
import androidx.room.Index
import com.cet6.worddaily.data.StudyStatus
import java.time.LocalDate

/**
 * 学习记录：某个词库里的某个单词被标记成了什么状态。
 *
 * 主键是 (bank, wordId)：bank 为词库类型名（CET4 / CET6），wordId 为词库下标。
 * 两个词库的下标互不相干，标记也各记各的。一个遍历周期内每个单词只会出现一天，
 * 所以「一个单词一条记录」既不会丢状态，也能让同一单词在下一轮出现时延续历史标记。
 */
@Entity(
    tableName = "study_records",
    primaryKeys = ["bank", "wordId"],
    indices = [Index(value = ["date"])]
)
data class StudyRecord(
    /** 词库类型名，见 [com.cet6.worddaily.data.BankType.name] */
    val bank: String,
    val wordId: Int,
    /** 该单词被展示的日期，格式 yyyy-MM-dd */
    val date: String,
    /** [StudyStatus.code] */
    val status: Int,
    val updatedAt: Long
) {
    val studyStatus: StudyStatus get() = StudyStatus.fromCode(status)

    fun localDate(): LocalDate = LocalDate.parse(date)
}
