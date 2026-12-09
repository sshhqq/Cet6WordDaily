# Cet6WordDaily · 六级每日一词

一个安卓 App：每天一个 CET-6（大学英语六级）单词，慢慢积累。

## 功能

- 内置 1000 词词库，从安装当天开始，按词库顺序每天推送一个新词
- 历史回顾：可以回看之前学过的单词
- 学习标记：标记已掌握的单词，记录学习进度

## 技术栈

- Kotlin + Jetpack Compose
- Room 本地数据库
- 词库数据打包在 `app/src/main/assets/cet6_words.json`

## 构建

用 Android Studio 打开本项目，同步 Gradle 后运行 `app` 模块即可。
