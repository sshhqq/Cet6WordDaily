package com.cet6.worddaily.data

import android.content.Context
import com.cet6.worddaily.data.local.StudyRecord
import com.cet6.worddaily.data.local.StudyRecordDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * 数据仓库：对外暴露「词库 / 今天 / 学习记录」三股数据流，
 * 屏蔽 assets 读取、Room 读写和 SharedPreferences 细节。
 */
class StudyRepository(
    context: Context,
    private val dao: StudyRecordDao
) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _bank = MutableStateFlow<WordBank?>(null)
    val bank: StateFlow<WordBank?> = _bank.asStateFlow()

    private val _today = MutableStateFlow(LocalDate.now())

    /** 当前本机日期。跨零点、用户改时间、时区变化时都会被刷新。 */
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    /** 所有学习记录，key 为 wordId。 */
    val records: Flow<Map<Int, StudyRecord>> =
        dao.observeAll().map { list -> list.associateBy { it.wordId } }

    /** 首次安装日期：既是历史回放的起点，也是每日选词的锚点（安装当天 = 第 1 个词）。 */
    val installDate: LocalDate by lazy {
        val saved = prefs.getLong(KEY_INSTALL_EPOCH_DAY, Long.MIN_VALUE)
        if (saved == Long.MIN_VALUE) {
            val now = LocalDate.now()
            prefs.edit().putLong(KEY_INSTALL_EPOCH_DAY, now.toEpochDay()).apply()
            now
        } else {
            LocalDate.ofEpochDay(saved)
        }
    }

    /**
     * 调度规则的版本迁移。
     *
     * 旧版本用固定日历（2026-01-01）做锚点，现在改为用安装日期做锚点，
     * 「某一天对应哪个单词」整体变了，旧标记会指向错误的单词，因此升级时清空一次标记。
     * 标记很少（每天至多一条），清空比留下错位数据更安全。
     */
    suspend fun migrateIfNeeded() {
        val version = prefs.getInt(KEY_SCHEDULER_VERSION, 0)
        if (version < SCHEDULER_VERSION) {
            dao.deleteAll()
            prefs.edit().putInt(KEY_SCHEDULER_VERSION, SCHEDULER_VERSION).apply()
        }
    }

    /** 词库只加载一次，进程内复用。 */
    suspend fun ensureBankLoaded() {
        if (_bank.value == null) {
            _bank.value = WordBank.load(appContext)
        }
    }

    /** 重新读取本机日期；幂等，日期没变时不会触发下游更新。 */
    fun refreshToday() {
        _today.value = LocalDate.now()
    }

    /**
     * 给某个单词打标记。传 [StudyStatus.UNMARKED] 表示取消标记（删除记录）。
     */
    suspend fun setStatus(wordId: Int, date: LocalDate, status: StudyStatus) {
        if (status == StudyStatus.UNMARKED) {
            dao.deleteByWordId(wordId)
        } else {
            dao.upsert(
                StudyRecord(
                    wordId = wordId,
                    date = date.toString(),
                    status = status.code,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private companion object {
        const val PREFS_NAME = "cet6_word_daily_prefs"
        const val KEY_INSTALL_EPOCH_DAY = "install_epoch_day"
        const val KEY_SCHEDULER_VERSION = "scheduler_version"
        const val SCHEDULER_VERSION = 2
    }
}
