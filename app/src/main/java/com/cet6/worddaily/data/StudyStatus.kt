package com.cet6.worddaily.data

/**
 * 学习状态：未标记 / 已掌握 / 未掌握。
 * [code] 是写入数据库的整型值，不要随意修改。
 */
enum class StudyStatus(val code: Int) {
    UNMARKED(0),
    MASTERED(1),
    NOT_MASTERED(2);

    companion object {
        fun fromCode(code: Int): StudyStatus =
            entries.firstOrNull { it.code == code } ?: UNMARKED
    }
}
