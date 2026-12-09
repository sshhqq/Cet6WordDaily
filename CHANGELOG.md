# 更新说明

## 2026-12-09（第二次）· 每日选词改为从安装当天开始

**类型**：行为调整（调度锚点变更），无新增功能
**升级方式**：直接覆盖安装

### 一、问题

安装当天首页显示的是「第 343 / 1000 词」（`fringe`），而不是词库第 1 个词。

### 二、原因

旧版本的调度锚点是**固定日历** `2026-01-01`：

```
下标 = floorMod(距 2026-01-01 的天数, 词库大小)
```

2026-12-09 距锚点 342 天，所以落在第 343 个词。好处是「哪一天是哪个词」只由日期决定，换设备、重装都不会乱；代价是中途安装的人第一天就落在周期中间，前面的词要等下一轮才见得到。

### 三、改动

调度锚点改为**首次安装日期**（已存在 SharedPreferences 里，历史回放的起点本来就是它）：

```
下标 = floorMod(距安装日期的天数, 词库大小)
```

| 文件 | 改动 |
|------|------|
| `data/DailyScheduler.kt` | 移除硬编码的 `ANCHOR_DATE`，所有函数改为显式接收 `anchor` 参数；仍是纯函数 |
| `data/HistoryBuilder.kt` | `build()` 的第二个参数语义明确为「起始日期 = 回放起点 + 调度锚点」 |
| `ui/MainViewModel.kt` | 以 `repository.installDate` 作为锚点计算今日单词、轮次与位置 |
| `data/StudyRepository.kt` | 新增 `migrateIfNeeded()` 版本迁移 |
| `data/local/StudyRecordDao.kt` | 新增 `deleteAll()`，供迁移清空标记 |
| `ui/HomeScreen.kt` | 进度卡说明文字改为「从安装当天开始按词库顺序学习」 |

### 四、行为变化

| 场景 | 改动前 | 改动后 |
|------|--------|--------|
| 安装当天 | 词库第 343 个词（`fringe`） | 词库第 1 个词（`abandon`） |
| 第 1000 天 | 进入第 2 轮 | 进入第 2 轮（不变） |
| 同一天多次打开 | 同一个词（不变） | 同一个词（不变） |
| 换设备 / 清除数据 | 进度与旧设备一致 | 从第 1 个词重新开始 |

### 五、⚠️ 升级会清空已有标记

「某一天对应哪个单词」整体变了，旧标记会指向错误的单词（例如你之前把 `fringe` 标成「已掌握」，改完后没有任何一天对应 `fringe`）。
因此**升级后首次启动会自动清空全部学习标记**——包括你今天刚打的那条「已掌握」。这是有意为之：每天至多一条标记，清空比留下错位数据更安全。

### 六、验证

`./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL，18 个单元测试全部通过**（新增「安装当天是第 1 个词」「安装当天只有一条历史记录且是第一个单词」等用例）。

---

## 2026-12-09（第一次）· 修复「朗读没有声音」

**影响版本**：1.0.0（首个版本）
**类型**：缺陷修复，无功能新增，无数据迁移
**升级方式**：直接覆盖安装（应用 ID 不变，debug 包为 `com.cet6.worddaily.debug`）

---

### 一、问题现象

安装后点击首页的「朗读单词」和「朗读例句」，没有任何声音，界面也没有任何报错或提示。

### 二、原因分析

三个问题叠加，其中第一个是主因：

| # | 原因 | 说明 |
|---|------|------|
| 1 | **Android 11+ 包可见性限制**（主因） | 清单未声明 TTS 查询，应用在 Android 11 及以上**看不到任何语音引擎**，`TextToSpeech` 初始化直接返回 ERROR |
| 2 | **失败完全静默** | 旧 `speak()` 写成 `if (ready) { ... }`，引擎未就绪时什么都不做，界面无任何提示，用户无法判断是坏了还是没点到 |
| 3 | **异步初始化丢请求 + 语言设置未校验** | 引擎就绪前点击的朗读被直接丢弃；`setLanguage(Locale.US)` 的返回值被忽略，设备缺少英语语音包时同样无声 |

### 三、改动内容

| 文件 | 改动 |
|------|------|
| `app/src/main/AndroidManifest.xml` | 新增 `<queries><intent><action android:name="android.intent.action.TTS_SERVICE" /></intent></queries>`，让应用在 Android 11+ 能看到语音引擎 |
| `app/src/main/java/com/cet6/worddaily/ui/components/Common.kt` | 重写 `TtsSpeaker`；新增 `TtsState` 枚举与 `openTtsSettings()` |
| `app/src/main/java/com/cet6/worddaily/ui/HomeScreen.kt` | 新增 `TtsHint` 提示卡片；`speaker` 改为由上层传入 |
| `app/src/main/java/com/cet6/worddaily/ui/Cet6App.kt` | 朗读器上移一层创建，切换底部 Tab 时不再反复销毁 / 重建引擎 |

`TtsSpeaker` 重写要点：

- **状态可见**：新增 `TtsState`（`INITIALIZING` / `READY` / `NO_ENGINE` / `NO_ENGLISH_VOICE`），界面可观察，失败不再静默。
- **请求不丢**：引擎就绪前点击的朗读会排队，就绪后自动补读。
- **语言回退**：依次尝试 `Locale.US` → `Locale.UK` → `Locale.ENGLISH`，并检查 `setLanguage` 返回值，区分「不支持」与「缺语音数据」。
- **音量通道**：设置 `AudioAttributes(USAGE_MEDIA, CONTENT_TYPE_SPEECH)` 并显式传 `KEY_PARAM_VOLUME = 1.0`，避免部分 ROM 把 TTS 路由到被静音的通道。
- **可恢复**：提供 `retry()`，用户装好引擎后可手动重新检测。

### 四、用户可感知的行为变化

| 场景 | 改动前 | 改动后 |
|------|--------|--------|
| 设备没有语音引擎 | 点击无反应、无提示 | 首页出现红色提示卡片，说明原因并提供「打开语音设置」「重新检测」 |
| 引擎缺少英语语音包 | 无声，无提示 | 提示卡片说明原因，引导下载英语语音包 |
| 引擎初始化中就点击 | 该次朗读被丢弃 | 排队，就绪后自动补读 |
| 切换「今日 / 历史」Tab | 每次都重建引擎，需重新初始化 | 引擎常驻，无额外等待 |
| 音量调节 | 走系统默认通道，可能被静音 | 走媒体音量通道 |

### 五、验证情况

- `./gradlew assembleDebug testDebugUnitTest` → **BUILD SUCCESSFUL**，15 个单元测试全部通过（词库、每日调度、历史回放）。
- 已确认合并后的清单（`merged_manifests/debug/.../AndroidManifest.xml`）中包含 `TTS_SERVICE` 的 `<queries>` 声明。
- APK 产物已重新生成，仍内含 1000 词词库资源。

### 六、未验证项（重要）

本机没有真机或模拟器，**实际发声效果未经验证**。如仍无声，请依据首页提示卡片判断：

1. 系统设置中是否安装并启用了语音引擎（国产 ROM 常自带「小爱 / 小艺 / 语音合成」，也可能需要安装 Google 文字转语音）；
2. 引擎内是否已下载**英语**语音包；
3. **媒体音量**是否不为 0（TTS 走媒体通道，不是铃声音量）。

### 七、兼容性

- 无数据库变更（Room schema 未变），无数据迁移；
- 最低系统版本不变（minSdk 26 / Android 8.0）；
- 无新增权限（系统 TTS 不需要任何权限）。
