package com.cet6.worddaily.data

import android.content.Context
import com.cet6.worddaily.data.local.StudyRecord
import com.cet6.worddaily.data.local.StudyRecordDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

/**
 * 数据仓库：对外暴露「当前词库 / 词库内容 / 锚点 / 今天 / 学习记录」几股数据流，
 * 屏蔽 assets 读取、Room 读写和 SharedPreferences 细节。
 *
 * 四级、六级两个词库各自独立：各自的锚点（第一次打开该词库的日期）、
 * 各自的学习标记，切换词库互不影响。
 */
class StudyRepository(
    context: Context,
    private val dao: StudyRecordDao
) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** 当前选中的词库；老用户默认六级，保持升级前行为不变。 */
    private val _bankType = MutableStateFlow(
        BankType.fromName(prefs.getString(KEY_BANK_TYPE, null))
    )
    val bankType: StateFlow<BankType> = _bankType.asStateFlow()

    private val _bank = MutableStateFlow<WordBank?>(null)
    val bank: StateFlow<WordBank?> = _bank.asStateFlow()

    /** 当前词库的锚点：第一次打开该词库的日期，当天 = 第 1 个词。 */
    private val _anchor = MutableStateFlow(anchorFor(_bankType.value))
    val anchor: StateFlow<LocalDate> = _anchor.asStateFlow()

    private val _today = MutableStateFlow(LocalDate.now())

    /** 当前本机日期。跨零点、用户改时间、时区变化时都会被刷新。 */
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    /** 当前词库的学习记录，key 为 wordId。 */
    val records: Flow<Map<Int, StudyRecord>> =
        combine(_bankType, dao.observeAll()) { type, list ->
            list.filter { it.bank == type.name }.associateBy { it.wordId }
        }

    /**
     * 某个词库的锚点。六级沿用旧版本的安装日期 key，老用户的进度不变；
     * 四级用自己的 key，第一次切过去时写入当天，从第 1 个词开始。
     */
    private fun anchorFor(type: BankType): LocalDate {
        val key = if (type == BankType.CET6) KEY_INSTALL_EPOCH_DAY else KEY_ANCHOR_CET4
        val saved = prefs.getLong(key, Long.MIN_VALUE)
        return if (saved == Long.MIN_VALUE) {
            val now = LocalDate.now()
            prefs.edit().putLong(key, now.toEpochDay()).apply()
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

    /** 加载当前词库；已加载则直接复用。 */
    suspend fun ensureBankLoaded() {
        if (_bank.value == null) {
            _bank.value = WordBank.load(appContext, _bankType.value)
        }
    }

    /** 切换词库：保存选择、换锚点、重新加载词库内容。 */
    suspend fun selectBank(type: BankType) {
        if (type == _bankType.value && _bank.value != null) return
        prefs.edit().putString(KEY_BANK_TYPE, type.name).apply()
        _bankType.value = type
        _anchor.value = anchorFor(type)
        _bank.value = null
        _bank.value = WordBank.load(appContext, type)
    }

    /** 重新读取本机日期；幂等，日期没变时不会触发下游更新。 */
    fun refreshToday() {
        _today.value = LocalDate.now()
    }

    /**
     * 给当前词库的某个单词打标记。传 [StudyStatus.UNMARKED] 表示取消标记（删除记录）。
     */
    suspend fun setStatus(wordId: Int, date: LocalDate, status: StudyStatus) {
        val bank = _bankType.value.name
        if (status == StudyStatus.UNMARKED) {
            dao.deleteByWordId(bank, wordId)
        } else {
            dao.upsert(
                StudyRecord(
                    bank = bank,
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
        const val KEY_ANCHOR_CET4 = "anchor_cet4_epoch_day"
        const val KEY_BANK_TYPE = "bank_type"
        const val KEY_SCHEDULER_VERSION = "scheduler_version"
        const val SCHEDULER_VERSION = 2
    }
}
