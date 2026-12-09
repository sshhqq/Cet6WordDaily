package com.cet6.worddaily.ui.components

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cet6.worddaily.data.StudyStatus
import com.cet6.worddaily.ui.theme.GreenContainerDark
import com.cet6.worddaily.ui.theme.GreenContainerLight
import com.cet6.worddaily.ui.theme.GreenDark
import com.cet6.worddaily.ui.theme.GreenLight
import com.cet6.worddaily.ui.theme.GreyContainerDark
import com.cet6.worddaily.ui.theme.GreyContainerLight
import com.cet6.worddaily.ui.theme.GreyDark
import com.cet6.worddaily.ui.theme.GreyLight
import com.cet6.worddaily.ui.theme.RedContainerDark
import com.cet6.worddaily.ui.theme.RedContainerLight
import com.cet6.worddaily.ui.theme.RedDark
import com.cet6.worddaily.ui.theme.RedLight
import java.util.Locale

/** 状态对应的前景色 / 容器色，随深浅色模式切换。 */
@Composable
fun statusColors(status: StudyStatus): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (status) {
        StudyStatus.MASTERED ->
            if (dark) GreenDark to GreenContainerDark else GreenLight to GreenContainerLight

        StudyStatus.NOT_MASTERED ->
            if (dark) RedDark to RedContainerDark else RedLight to RedContainerLight

        StudyStatus.UNMARKED ->
            if (dark) GreyDark to GreyContainerDark else GreyLight to GreyContainerLight
    }
}

fun statusLabel(status: StudyStatus): String = when (status) {
    StudyStatus.MASTERED -> "已掌握"
    StudyStatus.NOT_MASTERED -> "未掌握"
    StudyStatus.UNMARKED -> "未标记"
}

fun statusIcon(status: StudyStatus): ImageVector = when (status) {
    StudyStatus.MASTERED -> Icons.Rounded.CheckCircle
    StudyStatus.NOT_MASTERED -> Icons.Rounded.ErrorOutline
    StudyStatus.UNMARKED -> Icons.Rounded.RadioButtonUnchecked
}

@Composable
fun StatusChip(status: StudyStatus, modifier: Modifier = Modifier) {
    val (content, container) = statusColors(status)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = statusIcon(status),
                contentDescription = null,
                modifier = Modifier.size(14.dp)
            )
            Text(text = statusLabel(status), style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** 语音引擎状态，界面据此决定是否给出提示。 */
enum class TtsState {
    /** 引擎还在初始化 */
    INITIALIZING,

    /** 引擎可用，且支持英语 */
    READY,

    /** 设备上没有可用的 TTS 引擎（未安装 / 被禁用 / 看不到） */
    NO_ENGINE,

    /** 引擎可用但没有英语语音数据 */
    NO_ENGLISH_VOICE
}

/**
 * 朗读单词 / 例句，使用系统 TTS，无需任何权限。
 *
 * 关键点：
 * - Android 11+ 需要在清单里声明 `<queries>` 才能看到引擎，否则初始化直接失败；
 * - 初始化是异步的，就绪前点击的朗读会被暂存，就绪后自动补读，不再被丢弃；
 * - 任何失败都会体现在 [state] 上，由界面提示用户，而不是静默无声。
 */
class TtsSpeaker(context: Context) {

    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = null
    private var initStatus: Int? = null
    private var configured = false
    private var pendingText: String? = null

    var state by mutableStateOf(TtsState.INITIALIZING)
        private set

    init {
        engine = TextToSpeech(appContext) { status ->
            initStatus = status
            configure()
        }
        // 回调理论上可能先于赋值到达，两处都尝试一次配置
        configure()
    }

    private fun configure() {
        if (configured) return
        val status = initStatus ?: return
        val tts = engine ?: return
        configured = true

        if (status != TextToSpeech.SUCCESS) {
            state = TtsState.NO_ENGINE
            pendingText = null
            return
        }

        // 走媒体音量通道，避免部分 ROM 把 TTS 路由到被静音的通道
        runCatching {
            tts.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
        }

        state = if (applyEnglish(tts)) TtsState.READY else TtsState.NO_ENGLISH_VOICE

        pendingText?.let { text ->
            pendingText = null
            speakNow(tts, text)
        }
    }

    /** 依次尝试美式 / 英式 / 通用英语，返回是否成功设为英语。 */
    private fun applyEnglish(tts: TextToSpeech): Boolean {
        val candidates = listOf(Locale.US, Locale.UK, Locale.ENGLISH)
        var result = TextToSpeech.LANG_NOT_SUPPORTED
        for (locale in candidates) {
            result = runCatching { tts.setLanguage(locale) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (result >= TextToSpeech.LANG_AVAILABLE) return true
        }
        return result >= TextToSpeech.LANG_AVAILABLE
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        val tts = engine
        if (tts == null || initStatus != TextToSpeech.SUCCESS) {
            // 还在初始化就排队；确认没有引擎则直接放弃
            if (state == TtsState.INITIALIZING) pendingText = text
            return
        }
        speakNow(tts, text)
    }

    private fun speakNow(tts: TextToSpeech, text: String) {
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        val result = runCatching {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, "cet6-word")
        }.getOrDefault(TextToSpeech.ERROR)
        if (result == TextToSpeech.ERROR) {
            state = TtsState.NO_ENGINE
        }
    }

    /** 用户装好引擎后可以在界面上手动重试。 */
    fun retry() {
        val old = engine
        engine = null
        initStatus = null
        configured = false
        pendingText = null
        state = TtsState.INITIALIZING
        runCatching {
            old?.stop()
            old?.shutdown()
        }
        engine = TextToSpeech(appContext) { status ->
            initStatus = status
            configure()
        }
        configure()
    }

    fun shutdown() {
        runCatching {
            engine?.stop()
            engine?.shutdown()
        }
        engine = null
        initStatus = null
        configured = false
    }
}

@Composable
fun rememberTtsSpeaker(): TtsSpeaker {
    val context = LocalContext.current
    val speaker = remember { TtsSpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }
    return speaker
}

/** 打开系统的「文字转语音」设置页，逐级降级。 */
fun openTtsSettings(context: Context) {
    val candidates = listOf(
        Intent("com.android.settings.TTS_SETTINGS"),
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = runCatching { context.startActivity(intent) }.isSuccess
        if (ok) return
    }
}
