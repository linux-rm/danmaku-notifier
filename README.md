# 弹幕通知器（danmaku-notifier）

把手机通知变成屏幕上横向滚动弹幕的 Android 应用，基于 Kotlin + Jetpack Compose + Material3。

## 项目简介

应用通过 `NotificationListenerService` 读取通知，用一块不可触摸的悬浮层把内容画在屏幕顶部，每条通知排一行从右向左滑过，不弹窗、不打断当前操作。应用不申请联网权限，通知内容只在本机处理。

<img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/01.jpg" width="24%"><img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/02.jpg" width="49%"><img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/03.jpg" width="24%">

- 3 秒内相同内容不重复出现，避免同一通知刷屏
- 内容可裁剪：应用名、通知标题、副标题、发送者、正文各自开关，会话名始终保留
- 图标优先取通知大图、会话头像、字母头像，都没有才回退应用图标
- 样式可调：透明度、字号、滚动速度、垂直位置、描边宽度、文字颜色、描边颜色、背景颜色、HDR 高亮
- 适用范围三档：所有应用 / 仅选中的应用 / 排除选中的应用

## 权限与兼容性

| 权限 | 是否必需 | 作用 |
| --- | --- | --- |
| 通知使用权 | 必需 | 读取系统通知，弹幕内容的唯一来源 |
| 悬浮窗权限 | 必需 | Android 8+ 用 `TYPE_APPLICATION_OVERLAY` 绘制弹幕层 |
| 通知权限 | Android 13+ 需要 | 让「后台运行」的前台服务通知能够显示 |
| 后台保活（无障碍服务） | 可选 | 只用于保活与更稳的悬浮层：开启后窗口改用 `TYPE_ACCESSIBILITY_OVERLAY`。不读取屏幕内容，也不模拟点击 |
| 忽略电池优化 | 推荐 | 避免省电策略中断通知监听 |
| 读取应用列表 | 仅筛选用途 | 只在「仅选中 / 排除选中」模式下读取应用名，不用于其他目的 |

- 系统要求：Android 7.0（`minSdk 24`）及以上。
- HDR 高亮需要 Android 14+ 且当前屏幕支持 HDR；不满足时开关置灰并说明原因。

**无障碍不是必需的。** 不开启也能正常工作：Android 8 及以上靠「悬浮窗权限 + `TYPE_APPLICATION_OVERLAY`」。开启后只是窗口类型升级、存活更久；Android 7.x 没有 `TYPE_APPLICATION_OVERLAY`，回退到 `TYPE_PHONE`。

## 技术栈

- **Kotlin** — 主要开发语言
- **Jetpack Compose / Material3** — 设置界面与实时预览
- **AndroidX** — 通知监听、前台服务、无障碍服务
- **自定义 View** — `OutlineTextView` 负责描边文字与非 HDR 的位图缓存（`renderToBitmap`）
- **HDR** — API 29+ 用 `RGBA_F16` 位图与 `EXTENDED_SRGB` 色彩空间提亮，窗口按需申请 `desiredHdrHeadroom`

## 主要功能

### 通知采集
- `NotifyListener` — 监听系统通知，按适用范围过滤，拼装标题行与正文，3 秒内相同内容丢弃
- `Prefs` — 统一管理全部偏好（开关、适用范围、应用列表、样式、显示内容等）

### 弹幕层
- `DanmakuManager` — 悬浮窗创建、按行排队、动画与重建；行数按屏幕高度计算，最多 24 行；`rowBusyUntil` 保证同一行不会被新弹幕抢占
- 滚动固定从右向左，每行的 `layoutDirection` 固定为 LTR，保证阿拉伯语、希伯来语等 RTL 文字仍由 bidi 正确排版
- 窗口类型三级判断：无障碍服务已连接 → `TYPE_ACCESSIBILITY_OVERLAY`；Android 8+ → `TYPE_APPLICATION_OVERLAY`；更低版本 → `TYPE_PHONE`
- HDR 开启时窗口格式为 `RGBA_F16` 并申请 HDR headroom，创建失败自动回退为半透明窗口

### 保活
- `KeepAliveService` — 前台服务，30 秒一次看门狗；发现弹幕层被系统清掉就立即重建
- `AccessGuardService` — 可选的无障碍服务，45 秒心跳；总开关关闭时调用 `disableSelf()` 自行退出

### 界面
- `MainActivity` — 主页：总开关、实时预览、权限状态、测试弹幕、弹幕样式、显示内容、适用范围、关于
- `AppPickerActivity` — 选择应用：搜索、显示系统应用、切换适用范围
- `AboutScreen` — 关于页：版本、检查更新、许可、仓库地址、邮箱（`AboutActivity` 在文件末尾）
- `ColorPickerDialog` — 取色：十六进制输入、RGB 滑杆、透明度
- `PreviewDanmakuView` — 与真实弹幕共用同一套行构造，所见即所得
- `TestNotification` — 发出一条样例通知，2 秒后自动从通知栏撤下，弹幕照常滚完
- `ui/theme/Theme.kt` — 主题、间距与 Android 17 风格的通用组件（分组卡片、行开关、滑块行、色点、分区标题等），以及手势导航判断

<img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/04.jpg" width="19%"><img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/05.jpg" width="19%"><img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/06.jpg" width="19%"><img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/07.jpg" width="39%"><img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/08.jpg" width="19%"><img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/09.jpg" width="19%">

## 项目结构

```
app/src/main/java/com/linuxrm/danmaku/notifier/
├── MainActivity.kt         # 主页（HomeScreen）与界面逻辑
├── AppPickerActivity.kt    # 选择应用
├── AboutScreen.kt          # 关于页（含 AboutActivity）
├── ColorPickerDialog.kt    # 取色对话框
├── NotifyListener.kt       # 通知监听服务
├── DanmakuManager.kt       # 弹幕窗口、排队与动画；内含 DanmakuStyle 共享样式构造
├── PreviewDanmakuView.kt   # 主页实时预览
├── OutlineTextView.kt      # 描边文字与位图缓存
├── Hdr.kt                  # HDR 提亮与 HDR 背景 Drawable
├── KeepAliveService.kt     # 前台服务看门狗
├── AccessGuardService.kt   # 无障碍保活（可选）
├── TestNotification.kt     # 测试通知
├── Prefs.kt                # 偏好存储
└── ui/theme/Theme.kt       # 主题与通用组件、导航模式判断
```

## 构建

### 环境要求
- JDK 21
- AGP 9.5.3、Gradle 9.9.3（wrapper 已随仓库提供）
- Android SDK：`compileSdk = 37`（`compileSdkMinor = 2`，即 android-37.2），`minSdk = 24`，`targetSdk = 37`

### 命令
```bash
./gradlew assembleRelease
```

若本机存在 `~/my-release-key.jks` 且在 `local.properties` 中配置了 `KEYSTORE_PASS` / `KEY_PASS` / `KEY_ALIAS`，产物为已签名的 `app-release.apk`；否则输出 `app-release-unsigned.apk`，便于在无密钥环境（如 F-Droid 构建机）复现构建。release 变体开启了 R8 混淆与资源收缩。

### 使用
1. 安装后打开应用，授予「通知使用权」
2. 授予「悬浮窗权限」——弹幕层靠它显示
3. 按需开启「后台保活」与「忽略电池优化」，避免后台被系统清理
4. 需要时在「适用范围」里选择只对某些应用生效

## 多语言

`app/src/main/res/values-*` 提供 15 个语言：简中（基准 `values`）、繁中、英、日、韩、德、法、意、西、葡、俄、阿、希伯来、波斯、乌尔都；`res/xml/locales_config.xml` 登记全部语言。希伯来语保留 `values-iw`，兼容旧版资源查找。界面布局跟随系统 LTR/RTL，弹幕行本身固定 LTR 以保证混合文字不乱序。

## 隐私

不申请 `INTERNET` 权限，不接入统计或广告 SDK，不上传通知内容；读取到的通知只在本机处理。

## 许可证

GNU General Public License v3.0，全文见 [LICENSE](LICENSE)。

版权所有 (C) 2026 linux-rm

![](fastlane/metadata/android/zh-CN/images/phoneScreenshots/10.jpg)
