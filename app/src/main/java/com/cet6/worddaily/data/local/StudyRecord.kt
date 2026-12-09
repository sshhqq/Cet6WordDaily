package com.cet6.worddaily.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cet6.worddaily.data.StudyStatus
import java.time.LocalDate

/**
 * 学习记录：某个单词被标记成了什么状态。
 *
 * 主键是 wordId（词库下标）。一个遍历周期内每个单词只会出现一天，
 * 所以「一个单词一条记录」既不会丢状态，也能让同一单词在下一轮出现时延续历史标记。
 */
@Entity(
    tableName = "study_records",
    indices = [Index(value = ["date"])]
)
data class StudyRecord(
    @PrimaryKey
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
