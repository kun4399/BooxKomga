# BooxKomga

一个面向墨水屏平板的 Komga Android 客户端，强调黑白灰视觉、无动画、快速响应和低内存占用。

## 设计目标

- 简洁 UI：仅黑/白/灰配色，强调阅读信息密度
- 无动画：避免转场和微动效带来的拖影和延迟
- 性能优先：降低对象分配，保障翻页和列表流畅
- 隐私优先：登录凭据加密存储，禁用系统备份

## 当前能力

- 连接 Komga（主/备服务器地址）
- 书库浏览：全部系列、继续阅读、最近新增系列、最近新增书籍
- 全局系列搜索
- 章节/卷列表浏览与阅读
- 阅读器：
  - 左中右点击区域翻页/菜单
  - 单页/双页布局
  - 阅读方向切换
  - 缩放模式切换
  - 横屏自动双页
  - 长按旋转跨页
  - 阅读进度同步

## 安全与隐私

- 凭据安全：密码使用 Android Keystore（AES-GCM）加密后持久化
- 明文迁移：旧版本明文密码会在首次读取后自动迁移为密文
- 备份策略：`allowBackup=false`，并通过备份规则显式排除数据
- HTTP 兼容：保留局域网 Komga 常见 `http://` 场景，同时在 UI 中明确提示风险

## 架构概览（单模块）

```text
app/
  app/                  # 应用壳、导航、主状态机
  core/data/            # 模型、仓库、网络接口、存储
  core/ui/common/       # 通用无墨迹交互组件、分页列表
  core/ui/theme/        # 墨水屏主题与视觉 token
  feature/auth/ui/      # 登录
  feature/library/ui/   # 书库
  feature/search/ui/    # 搜索
  feature/books/ui/     # 书籍列表
  feature/reader/       # 阅读器状态与阅读逻辑
  feature/reader/ui/    # 阅读器 UI
  feature/settings/ui/  # 设置
```

## 开发环境

- Android Studio: 最新稳定版
- JDK: 17
- Android SDK: compileSdk 36
- minSdk: 26

## 构建与测试

```bash
./gradlew test
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

## 发布前建议

- 使用 `release` 构建验证资源收缩与混淆
- 在真机（墨水屏设备）上验证：
  - 长时间阅读稳定性
  - 横竖屏切换
  - 大图章节缓存行为
  - 局域网 HTTP/HTTPS 连接

详细步骤见 [RELEASE_CHECKLIST.md](RELEASE_CHECKLIST.md)。

## 许可证

本项目基于 [MIT License](LICENSE) 开源。
