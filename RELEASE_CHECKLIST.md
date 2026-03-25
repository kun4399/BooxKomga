# Release Checklist

## 代码质量

- [ ] `./gradlew test` 通过
- [ ] `./gradlew :app:lintDebug` 通过
- [ ] `./gradlew :app:assembleDebug` 通过
- [ ] `./gradlew :app:assembleRelease` 通过

## 功能回归

- [ ] 登录（主/备地址）正常
- [ ] 书库四种模式加载正常
- [ ] 搜索可用
- [ ] 阅读器翻页、设置、进度同步正常
- [ ] 旋转/横竖屏切换后布局正确

## 安全与隐私

- [ ] HTTP 风险提示可见
- [ ] 凭据加密存储生效
- [ ] 旧明文密码迁移生效
- [ ] 备份关闭与规则生效

## 发布资产

- [ ] 图标为黑白版本（Komelia 风格）
- [ ] README/SECURITY/LICENSE 最新
- [ ] CI 工作流通过
