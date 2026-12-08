# 弹幕通知器（danmaku-notifier）

把手机通知变成屏幕上横向滚动的弹幕的 Android 应用，基于 Kotlin + Jetpack Compose + Material3。

## 项目简介

应用通过 `NotificationListenerService` 读取通知，用无障碍悬浮窗在屏幕顶部叠加一层弹幕，每条通知从右向左滑过，不打断当前操作。

- 通知内容（会话名、发送者、副标题、正文）可自由裁剪
- 图标优先取大图 / 会话头像 / 字母头像，缺失时回退应用图标
- 字号、速度、位置、文字色、描边、背景、HDR 亮度均可调
- 15 种语言（含阿拉伯语、波斯语、乌尔都语、希伯来语四种 RTL 语言），界面布局跟随系统 LTR/RTL

## 技术栈

- **Kotlin** — 主要开发语言
- **Jetpack Compose / Material3** — 设置界面与预览
- **AndroidX** — NotificationListenerService、无障碍服务
- 自定义 View 绘制弹幕行（`OutlineTextView` 描边文字，`renderToBitmap` 缓存）

## 主要功能

### 通知采集
- `NotifyListener` — 监听系统通知，按应用白名单/黑名单过滤
- `Prefs` — 统一管理全部偏好（作用域、应用列表、透明度、字号、速度、位置、颜色等）

### 弹幕层
- `DanmakuManager` — 悬浮窗（`TYPE_ACCESSIBILITY_OVERLAY` / `TYPE_APPLICATION_OVERLAY`），按行排队、按 `rowBusyUntil` 防重叠
- 滚动方向固定从右向左，行内容 `layoutDirection` 固定 LTR，保证 RTL 语言文字仍由 bidi 正确排版
- 3 秒内相同内容去重，避免同一通知重复弹出

### 界面
- `MainActivity` — 设置列表（开关、滑块、颜色选择、应用选择）
- `AppPickerActivity` — 应用筛选
- `AboutActivity` — 关于页
- `PreviewDanmakuView` — 主界面内实时预览真实样式

## 项目结构

```
app/src/main/java/com/linuxrm/danmaku/notifier/
├── MainActivity.kt        # 设置主界面
├── AppPickerActivity.kt   # 应用筛选
├── AboutActivity.kt       # 关于页
├── NotifyListener.kt      # 通知监听服务
├── AccessGuardService.kt  # 无障碍悬浮层保活
├── DanmakuManager.kt      # 弹幕渲染与动画
├── PreviewDanmakuView.kt  # 预览视图
├── OutlineTextView.kt     # 描边文字
├── Prefs.kt               # 偏好存储
├── TestNotification.kt    # 测试通知
└── ui/theme/Theme.kt      # 主题（DanmakuTheme）与通用组件
```

## 快速开始

### 环境要求
- Android Studio（AGP 9.5.3 / Gradle 9.9.3）
- JDK 21
- Android SDK，`compileSdk = 37`（`compileSdkMinor = 2`，即 android-37.2），`minSdk = 24`，`targetSdk = 37`

### 构建
```bash
./gradlew assembleRelease
```
若本机存在 `~/my-release-key.jks` 且 `local.properties` 里配了 `KEYSTORE_PASS` / `KEY_PASS` / `KEY_ALIAS`，产物为已签名 `app-release.apk`；否则输出 `app-release-unsigned.apk`，便于在无密钥的环境（如 F-Droid 构建机）复现。

### 使用
1. 安装后进入应用，授予「通知使用权」
2. 开启无障碍服务（弹幕悬浮层依赖它）
3. 选择要监听的应用，调整字号、速度、位置与配色

## 多语言

`app/src/main/res/values-*` 提供 15 个 locale：简中、繁中、英、日、韩、德、法、意、西、葡、俄、阿、希伯来、波斯、乌尔都；`res/xml/locales_config.xml` 登记全部语言。希伯来语同时保留 `values-iw`，兼容旧版资源查找。

## 许可证

GNU General Public License v3.0，全文见 [LICENSE](LICENSE)。
