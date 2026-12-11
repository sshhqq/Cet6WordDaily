package com.cet6.worddaily.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.produceState
import coil.compose.AsyncImage
import com.cet6.worddaily.data.BankType
import com.cet6.worddaily.data.ConcreteWords
import com.cet6.worddaily.data.resolveWordImageUrl
import com.cet6.worddaily.data.StudyStatus
import com.cet6.worddaily.data.Word
import com.cet6.worddaily.ui.components.TtsSpeaker
import com.cet6.worddaily.ui.components.TtsState
import com.cet6.worddaily.ui.components.openTtsSettings
import com.cet6.worddaily.ui.components.statusColors
import java.time.LocalDate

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
    // 具象词表只加载一次：抽象词不配图，加载完成前也不显示配图框。
    val context = LocalContext.current
    produceState<Set<String>?>(initialValue = null) {
        value = ConcreteWords.load(context)
    }

    // 左右滑动切换词库：横向滑动超过 100px 换一个词库；纵向滑动仍归页面滚动，
    // 按钮点击不受影响。两个词库来回切。
    val banks = BankType.entries
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .pointerInput(bankType) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onDragEnd = {
                        val index = banks.indexOf(bankType)
                        if (totalDrag < -100f) {
                            onBankSelected(banks[(index + 1) % banks.size])
                        } else if (totalDrag > 100f) {
                            onBankSelected(banks[(index - 1 + banks.size) % banks.size])
                        }
                    },
                    onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
                )
            }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Header(state = state, bankType = bankType)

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
                showImage = ConcreteWords.isConcrete(word.word),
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
    bankType: BankType
) {
    // 顶部切换器和日期已按用户要求去掉：词库改用左右滑动切换，
    // 下面这行进度提示保留。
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

@Composable
private fun WordCard(
    word: Word,
    showImage: Boolean,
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
            // 具象词：单词 + 音标在左，配图在右；抽象词：不显示配图框，
            // 单词和音标占满卡片宽度。
            if (showImage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        WordHead(word = word, onSpeakWord = onSpeakWord)
                    }
                    WordImage(word = word)
                }
            } else {
                WordHead(word = word, onSpeakWord = onSpeakWord)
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

/** 单词 + 音标（卡片顶部；具象词在左列，抽象词占满卡片宽度）。 */
@Composable
private fun WordHead(
    word: Word,
    onSpeakWord: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
    }
}

/**
 * 单词配图（卡片右上角，140x180dp，圆角）。只有具象词会走到这里
 * （见 [ConcreteWords]）；抽象词不显示配图框。
 * 地址来自 [resolveWordImageUrl]：词库有 "img" 就用它，没有就联网
 * 按单词名搜一张真实图片。解析中显示加载圈，失败显示「暂无图片」；
 * 图片不打包进 App。
 */
@Composable
private fun WordImage(word: Word) {
    var imageUrl by remember(word.word) { mutableStateOf<String?>(null) }
    var failed by remember(word.word) { mutableStateOf(false) }
    LaunchedEffect(word.word) {
        failed = false
        imageUrl = null
        val resolved = resolveWordImageUrl(word)
        if (resolved == null) failed = true else imageUrl = resolved
    }
    Box(
        modifier = Modifier
            .width(140.dp)
            .height(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        when {
            failed -> {
                Text(
                    text = "暂无图片",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            imageUrl == null -> {
                CircularProgressIndicator(modifier = Modifier.size(32.dp))
            }
            else -> {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "单词 ${word.word} 的配图",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onError = { failed = true }
                )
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
