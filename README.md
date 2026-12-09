# Cet6WordDaily · 每日一词

一个安卓 App：每天一个 CET-4 / CET-6（大学英语四级 / 六级）单词，慢慢积累。

## 功能

- 内置四级、六级两个 1000 词词库，首页可自由切换；每个词库从第一次打开那天开始，按词库顺序每天推送一个新词，进度和标记各记各的
- 历史回顾：可以回看之前学过的单词
- 学习标记：标记已掌握的单词，记录学习进度

## 技术栈

- Kotlin + Jetpack Compose
- Room 本地数据库
- 词库数据打包在 `app/src/main/assets/cet4_words.json` 和 `cet6_words.json`

## 下载安装

到 [Releases](https://github.com/sshhqq/Cet6WordDaily/releases) 下载最新 APK，直接安装即可。每次代码更新都会自动打包发布新版本。

## 构建

用 Android Studio 打开本项目，同步 Gradle 后运行 `app` 模块即可。

## 致谢

四级词库的单词、音标与中文释义数据来自开源词典 [ECDICT](https://github.com/skywind3000/ECDICT)（MIT License，Copyright (c) 2025 Linwei），例句为本项目原创。
