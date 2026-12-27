# 进度 · QuickBar

> 2026-12-27 起：GitHub 为唯一维护入口，本地源码/APK/构建目录已清理；以后从这里读进度。

## 当前状态（2026-12-27）

- 最新版本：1.5.0（versionCode 7），包名 `com.quanye.quickbar`，minSdk 29
- 源码：`main` 分支，提交 `699bcca836414e0fe4a42b03bca7e3d63e67d953`
- Tag：`v1.5.0`
- Release：https://github.com/Dreamboat-Q/quanye-quickbar/releases/tag/v1.5.0
- 发布 APK：`quickbar-1.5.0.apk`，29,223 字节，SHA-256 `4FBC195950EE662E5C2E0A6BA6AA2C05E71443798736F993DD709AF35E567437`
- 签名证书 SHA-256：`F2B994E9E298F6B07337C9F205233A49327AAF14AA39BAF3902FC4216CB3F34D`（签名密钥另行私有保存，不公开）
- 当前功能：HyperOS 4 下仿旧版小爱 5.0 智能捷径的底部悬浮快捷条；深色底部弹窗、5 个 68dp 圆钮按宽度铺满、仿旧版输入栏+独立发送圆钮；点输入栏聚焦小爱原生输入框；5 个按钮可自定义，默认高德地图/云宠智能/微信/支付宝/快捷磁贴；跟随系统窗口动画缩放，关闭动画时直接出现/消失。
- 已核对：APK 包名、版本、签名与 SHA-256；发布资产已上传 GitHub Release。

## 关键约束

- 这是无障碍覆盖层，只在打开超级小爱或本应用时显示，不是旧版 6 个可横滑的原生功能捷径。
- 未来覆盖升级必须沿用同一签名 keystore；构建脚本位于仓库根目录 `build.ps1`。

## 历史节点

- 2026-12-24：1.5.0 源码提交并发布 v1.5.0 Release（5 个圆钮铺满整行 + 输入栏 + 应用选择）。
- 2026-12-25：补发/核对 GitHub Release 与 APK SHA-256。
- 2026-12-27：补 `PROGRESS.md`；本地工作副本清理，后续只从 GitHub 读取/维护。
