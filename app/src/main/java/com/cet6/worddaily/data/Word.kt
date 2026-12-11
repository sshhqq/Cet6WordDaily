package com.cet6.worddaily.data

/**
 * 词库中的单个单词。
 *
 * @param id        单词在词库中的序号（0 起），也是本地学习记录的存储主键。
 * @param word      单词本身
 * @param phonetic  音标
 * @param meaning   中文释义（含词性）
 * @param example   英文例句
 * @param exampleCn 例句中文翻译
 * @param imageUrl  单词配图地址（可选；JSON 字段 "img"，缺省为 null 时用单词名拼联网占位图）
 */
data class Word(
    val id: Int,
    val word: String,
    val phonetic: String,
    val meaning: String,
    val example: String,
    val exampleCn: String,
    val imageUrl: String? = null
)
