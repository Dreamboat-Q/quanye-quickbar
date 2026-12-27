# 快捷悬浮条 QuickBar

澎湃 OS / HyperOS 4 下仿旧版「小爱 5.0 智能捷径」的底部悬浮快捷条：仅在打开超级小爱或本应用时出现，不读取屏幕内容、不联网、无通知。

> 2026-12-27 起 GitHub 为本项目唯一维护入口；本地工作副本与 APK 已清理。完整进度见 [PROGRESS.md](PROGRESS.md)。

## 当前版本 1.5.0 (versionCode 7)

- 一整块深色底部弹窗（顶部 28dp 圆角），不是“黑胶囊 + 白色原生输入框”。
- 5 个圆钮按屏幕宽度等宽平分整行，68dp 圆钮，不再集中挤在中间。
- 圆钮下方是仿旧版深色圆角输入栏 + 独立圆形发送箭头；点输入栏会收起悬浮层并点击小爱原生输入框。
- 跟随系统窗口/动画缩放动效；关闭动效时直接出现/消失。
- 5 个按钮可在应用内自由替换，默认：高德地图 / 云宠智能 / 微信 / 支付宝 / 快捷磁贴。

## 下载 / 发布

- GitHub Release：https://github.com/Dreamboat-Q/quanye-quickbar/releases/tag/v1.5.0
- 发布资产：`quickbar-1.5.0.apk`（29,223 字节）
- SHA-256：`4FBC195950EE662E5C2E0A6BA6AA2C05E71443798736F993DD709AF35E567437`

## 构建

`build.ps1`（Windows，需 Android SDK build-tools 36.0.0、platform android-36、JDK）。脚本使用同签名 `build\qb.keystore`（不随公开仓库公开），输出 `quickbar-1.5.0.apk`。

## 安装

`adb install -r quickbar-1.5.0.apk`，然后在 设置 → 无障碍 → 已下载的应用 → 快捷悬浮条 开启。
