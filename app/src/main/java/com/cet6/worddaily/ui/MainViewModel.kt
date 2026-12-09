package com.cet6.worddaily.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cet6.worddaily.Cet6Application
import com.cet6.worddaily.data.BankType
import com.cet6.worddaily.data.DailyScheduler
import com.cet6.worddaily.data.HistoryBuilder
import com.cet6.worddaily.data.HistoryItem
import com.cet6.worddaily.data.StudyRepository
import com.cet6.worddaily.data.StudyStatus
import com.cet6.worddaily.data.Word
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZonedDateTime

/** 首页状态。 */
data class HomeUiState(
    val loading: Boolean = true,
    val date: LocalDate = LocalDate.now(),
    val word: Word? = null,
    val status: StudyStatus = StudyStatus.UNMARKED,
    val cycle: Int = 1,
    val position: Int = 0,
    val bankSize: Int = 0,
    val masteredCount: Int = 0,
    val notMasteredCount: Int = 0,
    val markedCount: Int = 0,
    val meaningHidden: Boolean = false
)

enum class HistoryFilter(val label: String) {
    ALL("全部"),
    MASTERED("已掌握"),
    NOT_MASTERED("未掌握"),
    UNMARKED("未标记");

    fun matches(status: StudyStatus): Boolean = when (this) {
        ALL -> true
        MASTERED -> status == StudyStatus.MASTERED
        NOT_MASTERED -> status == StudyStatus.NOT_MASTERED
        UNMARKED -> status == StudyStatus.UNMARKED
    }
}

class MainViewModel(private val repository: StudyRepository) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)
    private val meaningHidden = MutableStateFlow(false)

    val historyFilter: StateFlow<HistoryFilter> = filter.asStateFlow()

    /** 当前词库（四级 / 六级）。 */
    val bankType: StateFlow<BankType> = repository.bankType

    val homeState: StateFlow<HomeUiState> = combine(
        repository.bank,
        repository.today,
        repository.records,
        meaningHidden,
        repository.anchor
    ) { bank, today, records, hidden, anchor ->
        if (bank == null) {
            HomeUiState(loading = true, date = today, meaningHidden = hidden)
        } else {
            // 锚点 = 第一次打开该词库的日期：当天就是词库第 1 个词
            val word = DailyScheduler.wordOf(today, anchor, bank)
            val mastered = records.values.count { it.studyStatus == StudyStatus.MASTERED }
            val notMastered = records.values.count { it.studyStatus == StudyStatus.NOT_MASTERED }
            HomeUiState(
                loading = false,
                date = today,
                word = word,
                status = records[word.id]?.studyStatus ?: StudyStatus.UNMARKED,
                cycle = DailyScheduler.cycleNumber(today, anchor, bank.size),
                position = DailyScheduler.positionInCycle(today, anchor, bank.size),
                bankSize = bank.size,
                masteredCount = mastered,
                notMasteredCount = notMastered,
                markedCount = mastered + notMastered,
                meaningHidden = hidden
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val history: StateFlow<List<HistoryItem>> = combine(
        repository.bank,
        repository.today,
        repository.records,
        filter,
        repository.anchor
    ) { bank, today, records, currentFilter, anchor ->
        if (bank == null) {
            emptyList()
        } else {
            HistoryBuilder.build(bank, anchor, today, records)
                .filter { currentFilter.matches(it.status) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.migrateIfNeeded()
            repository.ensureBankLoaded()
        }

        // 每日自动刷新：精确睡到下一个零点；同时每分钟兜底检查一次，
        // 避免设备休眠导致计时器不准而错过跨天。
        viewModelScope.launch {
            while (isActive) {
                repository.refreshToday()
                val untilMidnight = DailyScheduler.millisUntilNextMidnight(ZonedDateTime.now())
                delay(minOf(untilMidnight + 500L, POLL_INTERVAL_MS))
            }
        }
    }

    /** 回到前台、或收到系统日期变更广播时调用。 */
    fun refreshDate() = repository.refreshToday()

    fun setFilter(value: HistoryFilter) {
        filter.value = value
    }

    /** 切换四级 / 六级词库。 */
    fun onBankSelected(type: BankType) {
        viewModelScope.launch { repository.selectBank(type) }
    }

    fun toggleMeaningHidden() {
        meaningHidden.value = !meaningHidden.value
    }

    /** 首页打卡按钮：再次点击同一个状态视为取消标记。 */
    fun onStatusClick(word: Word, date: LocalDate, target: StudyStatus, current: StudyStatus) {
        val next = if (current == target) StudyStatus.UNMARKED else target
        setStatus(word, date, next)
    }

    /** 直接指定状态（历史记录页的「已掌握 / 未掌握 / 取消」）。 */
    fun setStatus(word: Word, date: LocalDate, status: StudyStatus) {
        viewModelScope.launch { repository.setStatus(word.id, date, status) }
    }

    companion object {
        private const val POLL_INTERVAL_MS = 60_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Cet6Application
                MainViewModel(app.repository)
            }
        }
    }
}
