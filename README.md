# BooxKomga

BooxKomga is an Android client for Komga designed for e-ink reading devices.  
The app focuses on a clean black/white/gray interface, no animations, and smooth low-memory reading performance.

## Features

- Connect to Komga server (primary + backup server URL)
- Library browsing:
  - Keep Reading
  - All Series
  - Recently Added Series
  - Recently Added Books
- Global series search
- Reader features:
  - Left/center/right tap zones
  - Single page / double page layouts
  - Reading direction switch (RTL/LTR)
  - Scale modes
  - Auto double-page in landscape
  - Long-press rotate spread
  - Read progress sync

## Screenshots

![Library/Home](docs/screenshots/home.png)
![Reader](docs/screenshots/reader.png)
![Settings](docs/screenshots/settings.png)

## Local Development

Requirements:

- Android Studio (latest stable)
- JDK 17
- Android SDK (compileSdk 36)

Basic commands:

```bash
./gradlew test
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

Build signed release APK (first time + later releases):

```bash
# one-time setup: generate release keystore + signing.properties
./scripts/init-release-signing.sh

# build signed release APK
./gradlew :app:assembleRelease

# optional: build, verify signature, and publish GitHub release
./scripts/release-android.sh v0.0.2
```

---

# BooxKomga（中文）

BooxKomga 是一个为电子书阅读设备设计的 Komga Android 客户端。  
应用强调黑白灰简洁视觉、无动画，以及低内存占用下的流畅阅读体验。

## 功能

- 连接 Komga 服务器（主/备地址）
- 书库浏览：
  - 继续阅读
  - 全部系列
  - 最近新增系列
  - 最近新增书籍
- 全局系列搜索
- 阅读器能力：
  - 左/中/右点击区域翻页与菜单
  - 单页/双页布局
  - 阅读方向切换（RTL/LTR）
  - 缩放模式
  - 横屏自动双页
  - 长按旋转跨页
  - 阅读进度同步

## 截图

![首页/书库](docs/screenshots/home.png)
![阅读器](docs/screenshots/reader.png)
![设置](docs/screenshots/settings.png)

## 本地开发

环境要求：

- Android Studio（最新稳定版）
- JDK 17
- Android SDK（compileSdk 36）

基础命令：

```bash
./gradlew test
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

签名 Release APK（首次和后续版本）：

```bash
# 首次初始化：生成 release keystore + signing.properties
./scripts/init-release-signing.sh

# 构建已签名 release APK
./gradlew :app:assembleRelease

# 可选：构建 + 验签 + 发布 GitHub release
./scripts/release-android.sh v0.0.2
```
