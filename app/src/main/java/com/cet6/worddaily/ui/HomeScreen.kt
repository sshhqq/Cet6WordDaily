package com.cet6.worddaily.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cet6.worddaily.data.BankType
import com.cet6.worddaily.data.StudyStatus
import com.cet6.worddaily.data.Word
import com.cet6.worddaily.ui.components.TtsSpeaker
import com.cet6.worddaily.ui.components.TtsState
import com.cet6.worddaily.ui.components.openTtsSettings
import com.cet6.worddaily.ui.components.statusColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy年M月d日 EEEE", Locale.CHINA)

/** 首页：今天的单词 + 释义 + 例句 + 掌握状态。 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    bankType: BankType,
    onBankSelected: (BankType) -> Unit,
    speaker: TtsSpeaker,
    onStatusClick: (Word, LocalDate, StudyStatus, StudyStatus) -> Unit,
    onToggleMeaning: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Header(state = state, bankType = bankType, onBankSelected = onBankSelected)

        val word = state.word
        if (state.loading || word == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            WordCard(
                word = word,
                meaningHidden = state.meaningHidden,
                onToggleMeaning = onToggleMeaning,
                onSpeakWord = { speaker.speak(word.word) },
                onSpeakExample = { speaker.speak(word.example) }
            )

            TtsHint(speaker = speaker)

            MarkRow(
                status = state.status,
                onMastered = { onStatusClick(word, state.date, StudyStatus.MASTERED, state.status) },
                onNotMastered = { onStatusClick(word, state.date, StudyStatus.NOT_MASTERED, state.status) }
            )

            ProgressCard(state = state)
        }
    }
}

@Composable
private fun Header(
    state: HomeUiState,
    bankType: BankType,
    onBankSelected: (BankType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BankSwitcher(bankType = bankType, onBankSelected = onBankSelected)
        Text(
            text = state.date.format(dateFormatter),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (state.bankSize > 0) {
                "${bankType.label}词库 · 第 ${state.cycle} 轮 · 今日第 ${state.position} / ${state.bankSize} 词"
            } else {
                "正在加载词库…"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 四级 / 六级词库切换。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BankSwitcher(
    bankType: BankType,
    onBankSelected: (BankType) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        BankType.entries.forEachIndexed { index, type ->
            SegmentedButton(
                selected = bankType == type,
                onClick = { onBankSelected(type) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = BankType.entries.size
                )
            ) {
                Text(text = "${type.label}词库")
            }
        }
    }
}

@Composable
private fun WordCard(
    word: Word,
    meaningHidden: Boolean,
    onToggleMeaning: () -> Unit,
    onSpeakWord: () -> Unit,
    onSpeakExample: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = word.word,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = word.phonetic,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.size(4.dp))
                IconButton(onClick = onSpeakWord) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "朗读单词",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(text = "释义")
                TextButton(onClick = onToggleMeaning) {
                    Icon(
                        imageVector = if (meaningHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(text = if (meaningHidden) "显示" else "遮挡")
                }
            }

            if (meaningHidden) {
                Text(
                    text = "已遮挡，先自己回忆一下，再点「显示」。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = word.meaning,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            SectionTitle(text = "例句")
            Text(
                text = word.example,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (word.exampleCn.isNotBlank()) {
                Text(
                    text = word.exampleCn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onSpeakExample) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(text = "朗读例句")
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/** 语音引擎不可用时给出明确提示与修复入口，避免「点了没声音又不知道为什么」。 */
@Composable
private fun TtsHint(speaker: TtsSpeaker) {
    val state = speaker.state
    if (state == TtsState.READY || state == TtsState.INITIALIZING) return

    val context = LocalContext.current
    val message = when (state) {
        TtsState.NO_ENGINE ->
            "没有检测到系统语音引擎，所以朗读没有声音。请在系统设置中安装或启用「文字转语音」，并确认媒体音量不为 0。"

        TtsState.NO_ENGLISH_VOICE ->
            "系统语音引擎缺少英语语音数据，朗读可能无声或读音不准。可在「文字转语音」设置中下载英语语音包。"

        else -> return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { openTtsSettings(context) }) {
                    Text(text = "打开语音设置")
                }
                TextButton(onClick = { speaker.retry() }) {
                    Text(text = "重新检测")
                }
            }
        }
    }
}

@Composable
private fun MarkRow(
    status: StudyStatus,
    onMastered: () -> Unit,
    onNotMastered: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MarkButton(
            modifier = Modifier.weight(1f),
            text = "已掌握",
            icon = Icons.Rounded.CheckCircle,
            target = StudyStatus.MASTERED,
            current = status,
            onClick = onMastered
        )
        MarkButton(
            modifier = Modifier.weight(1f),
            text = "未掌握",
            icon = Icons.Rounded.ErrorOutline,
            target = StudyStatus.NOT_MASTERED,
            current = status,
            onClick = onNotMastered
        )
    }
}

@Composable
private fun MarkButton(
    modifier: Modifier,
    text: String,
    icon: ImageVector,
    target: StudyStatus,
    current: StudyStatus,
    onClick: () -> Unit
) {
    val selected = current == target
    val (content, container) = statusColors(target)
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (selected) container else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) content else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = if (selected) "$text（已选）" else text,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun ProgressCard(state: HomeUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "本轮进度", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${state.position} / ${state.bankSize}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LinearProgressIndicator(
                progress = {
                    if (state.bankSize == 0) 0f
                    else state.position.toFloat() / state.bankSize.toFloat()
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = "已掌握",
                    value = state.masteredCount,
                    status = StudyStatus.MASTERED
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = "未掌握",
                    value = state.notMasteredCount,
                    status = StudyStatus.NOT_MASTERED
                )
                StatTile(
                    modifier = Modifier.weight(1f),
                    label = "已标记",
                    value = state.markedCount,
                    status = StudyStatus.UNMARKED
                )
            }

            Text(
                text = "从安装当天开始按词库顺序学习，每天 00:00 自动切换到下一个单词；" +
                    "同一天内打开始终是同一个词，一个周期内不重复。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatTile(
    modifier: Modifier,
    label: String,
    value: Int,
    status: StudyStatus
) {
    val (content, container) = statusColors(status)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = container,
        contentColor = content
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value.toString(), style = MaterialTheme.typography.titleLarge)
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}
