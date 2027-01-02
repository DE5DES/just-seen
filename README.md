<div align="center">
  <img src="./assets/splash-icon.png" alt="Just Seen Icon" width="108" height="108" />
  <h1>Just Seen</h1>
  <p><strong>极简深色、离线优先的个人电影与剧集观影记录 Android 应用</strong></p>
  <p>A minimalist, pure-dark, offline-first personal movie &amp; TV series watch log for Android, built natively with <strong>Kotlin</strong> and <strong>Jetpack Compose</strong>.</p>
  <p>
    <a href="./LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" /></a>
    <img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(arm64--v8a)-3DDC84.svg" alt="Platform: Android 8.0+" />
    <img src="https://img.shields.io/badge/Stack-Kotlin%20%2B%20Jetpack%20Compose-7F52FF.svg" alt="Stack: Kotlin + Jetpack Compose" />
    <img src="https://img.shields.io/badge/Versioning-UTC%20CalVer-black.svg" alt="Versioning: UTC CalVer" />
  </p>
</div>

---

## 核心特性

- **纯原生极致轻量（~1.4 MB）**：基于 Kotlin + Jetpack Compose（`compose.foundation` 深度定制，零 Material3 与跨平台运行时依赖）原生构建，配合 R8 代码与资源裁剪，安装包仅约 **1.4 MB**，冷启动迅捷，千部片库保持高刷跟手流畅。
- **只记「看过」，极致精简**：没有星级评分、短评、想看清单或社交信息流；每部作品只记录**观影日期**（具体日期 `YYYY-MM-DD` 或「未知日期」），剧集支持按季 / 篇名分别记录。
- **极端纯黑白 · 无框极简美学 & 全站统一快速滑动轴**：回归绝对纯黑（`#000000`）与绝对纯白（`#FFFFFF`）、零红零暖偏的去卡片去底栏画布，杜绝大面积刺眼纯白块——主操作按钮与选中控件采用深黑/深炭底 + 纯白清晰描边 + 抬粗纯白字，让彩色原版电影海报成为屏幕唯一色彩主角；首页默认 3 列海报墙并可一键切换时间轴，支持 `全部 / 电影 / 剧集` 一级筛选与动态二级类型横条；全 App 关闭系统默认滚动条，改用右侧自绘极简可拖动快速滑动轴（平时自动隐藏、滚动浮现、静止平滑渐隐，海报墙带年月胶囊），点顶部标题平滑回顶。
- **原产国高赞高清海报优先**：自动按作品原产国语言（`original_language`）从 TMDB 挑选高赞高清原版海报，兼顾精致度与全 App 视觉统一。
- **直觉化统一搜片入口**：输入关键词实时过滤本地已看记录（支持空格多词 AND 匹配，覆盖片名、原名、导演/主创、年份、观影日期与季名），按需一键检索 TMDB 录入新片；已看过条目直达本地详情，返回时保留原搜索词与结果且不抢弹键盘。
- **离线优先、本地隐私**：标记后立即将元数据快照原子写入本地磁盘并缓存高清海报；无账号、无遥测、无云端同步，仅提供本地 **JSON 一键导入 / 导出**备份；支持编辑页原地「重新匹配 TMDB 资料」应对条目变更或合并。
- **历史可溯观影报告 & 9:16 长图导出**：支持按 `月度 / 年度 / 全部` 任意切换有记录的历史年份与月份（跨年/新月自动落至最近有记录周期）；统计片量、观看次数、分级优雅时长换算、类型分布、高频导演/主创与年代分布；「精选海报墙」采用 4 维贝叶斯口碑与多样性评选，支持按具体周期独立自选排序，静默保鲜评分并自动修复失效条目；原生 Canvas 一键导出 1080×1920 深色极简高清长图至相册。
- **细节与无损升级**：100% 尊重系统默认字体并整体抬粗字重，适配大字体与窄屏；配备无环单黑切口纯黑白版「脑洞爆米花」自适应图标与 Android 13+ 系统单色主题图标；旧版本直接覆盖安装即可自动无损继承全部本地片库、海报缓存与 TMDB 配置。

---

## 下载与安装

1. 前往本仓库的 [Releases](https://github.com/DE5DES/just-seen/releases) 页面，下载最新版本的 `JustSeen-<version>-arm64-v8a.apk`（适用于绝大多数现代 Android 8.0+ 手机）。
2. （可选，推荐）校验安装包完整性：
   ```bash
   shasum -a 256 -c SHA256SUMS.txt
   ```
3. 在手机上安装 APK（旧版用户直接覆盖安装即可无损迁移），打开后按下方教程填入你自己的 TMDB API Key 即可使用。

### 自动更新 / Obtainium

- **应用内静默检查**：Just Seen 启动后会静默检查 GitHub Releases 最新版本（优先通过 `releases/latest` 跳转零限流识别，并按需补充更新说明，每 24 小时最多检查一次；离线或失败零打扰，不弹窗、不加多余开关）。检测到新版本时，仅在首页右上角设置图标亮一个极小白点；点进「设置」点击底部版本号行可查看说明、直接拉起系统浏览器下载最新 APK 或忽略当前版本，平时点击版本号行也可随时手动检查更新。
- **使用 Obtainium 自动追踪（零侵入）**：如果你已安装 [Obtainium](https://github.com/ImranR98/Obtainium)，可直接添加本仓库地址 `https://github.com/DE5DES/just-seen`（自动识别 GitHub Releases 内的 `arm64-v8a` APK），无需额外权限即可接收新版本推送与一键更新。

---

## 如何获取并导入你的 TMDB API Key

为了遵守 TMDB 使用条款、保护个人隐私并避免公用额度被刷爆，**Just Seen 不内置任何公用 API Key，也不架设中转服务器**。所有用户都可以免费申请自己的专属 Key，全程约 2 分钟：

### 第 1 步：注册并登录 TMDB 账号
1. 访问 [The Movie Database (TMDB)](https://www.themoviedb.org/) 注册一个免费账号（需完成邮箱验证）。
2. 登录后点击右上角头像 → **设置（Settings）**。

### 第 2 步：申请免费个人 API 密钥
1. 在设置页左侧菜单点击 **API**（或直接打开 [https://www.themoviedb.org/settings/api](https://www.themoviedb.org/settings/api)）。
2. 点击 **Create（创建）**，类型选择 **Developer（开发者）**。
3. 同意使用条款，按页面提示填写基本信息（个人自用填写简单说明即可，例如应用名 `Just Seen`，用途 `Personal offline movie log`，网址可填 `https://github.com/DE5DES/just-seen`）。
4. 提交后即可在 API 页面看到你的密钥。

### 第 3 步：复制凭据（两种格式均支持）
TMDB 页面会同时提供以下两种凭据，**Just Seen 均会自动识别，任选其一复制即可**：
- **API Key（v3 auth）**：32 位左右的字母数字字符串（例如 `a1b2c3...`）
- **API Read Access Token（v4 auth）**：以 `eyJ` 开头的较长令牌

### 第 4 步：导入到 Just Seen
1. 打开手机上的 **Just Seen**，点击首页右上角的 **设置** 图标（滑块图标）。
2. 点击 **TMDB API Key** 一行原地展开输入框，粘贴刚才复制的密钥并点击 **保存**。
3. （可选）如果你所在网络无法直连 `api.themoviedb.org` 且未开启系统代理，可点击下方的 **自定义代理** 填入你的 TMDB 反代域名（例如 `https://your-tmdb-proxy.example.com`）；如果手机已开代理或可直连，**留空即可**。
4. 返回首页点击左上角 **搜片** 即可搜索并记录电影与剧集。

> **隐私说明**：你的 TMDB API Key 仅保存在本机应用私有存储中，不会上传到任何第三方服务器；导出本地 JSON 备份时**不会**包含你的 API Key。

---

## 本地 JSON 备份格式

在「设置」中可随时通过「导出备份 / 导入备份」读写本地 JSON 文件（默认文件名 `just-seen-backup-YYYY-MM-DD.json`）。备份文件仅包含你的观影记录与元数据快照，方便换机或长期归档，顶层结构如下：

```json
{
  "version": 2,
  "exported_at": 1798437000000,
  "movies": [
    {
      "media_type": "movie",
      "tmdb_id": 872585,
      "title": "奥本海默",
      "watched_date": "2026-12-20",
      "date_unknown": false,
      "logs": [
        { "id": 1, "watched_date": "2026-12-20", "date_unknown": false, "season_label": "" }
      ]
    }
  ]
}
```

---

## 版本号规范（UTC CalVer）

本项目采用基于 **UTC 时间的日历版本号（CalVer）**，而非传统的 `1.0 / 2.0`：

- **对外版本号 / Git Tag / `versionName`**：`YYYY.MM.DD-HHMMZ`（例如 `2027.01.01-1753Z`，精确到 UTC 分钟，一目了然且单日多次发版不冲突）。
- **Android `versionCode`**：对应同一 UTC 时刻的 Unix 分钟整数（`floor(utcMs / 60000)`），满足 Android 32 位有符号整数严格递增约束。

---

## 从源码构建

### 环境要求

- **JDK 17**
- **Android SDK**（`compileSdk 36` / `targetSdk 36` / `minSdk 26`）
- *（可选）* Node.js 20+：仅在使用 `node scripts/set-utc-version.mjs` 刷新 UTC 版本号时需要

### 本地测试与打包步骤

```bash
git clone https://github.com/DE5DES/just-seen.git
cd just-seen

# 1. 运行本地 JUnit 单元测试（无需连接真机）
./gradlew :app:testDebugUnitTest

# 2. 编译 arm64-v8a Release APK
./gradlew :app:assembleRelease
```

生成的 APK 位于 `app/build/outputs/apk/release/app-release.apk`。

### 自定义 Release 签名（可选）

未配置正式签名时，本地编译会回退到 `debug` 签名方便快速测试。如需使用自己的正式签名密钥，可在项目根目录创建 `keystore.properties`（已被 `.gitignore` 忽略）：

```properties
storeFile=/absolute/path/to/release.keystore
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

或设置环境变量：`JUST_SEEN_KEYSTORE_PATH`、`JUST_SEEN_KEYSTORE_PASSWORD`、`JUST_SEEN_KEY_ALIAS`、`JUST_SEEN_KEY_PASSWORD`。

---

## 声明与致谢

- **TMDB 数据归属声明**：本应用使用 TMDB API，但未获得 TMDB 的认可或认证。  
  *This product uses the TMDB API but is not endorsed or certified by TMDB.*
- 感谢 [Kotlin](https://kotlinlang.org)、[Jetpack Compose](https://developer.android.com/compose)、[OkHttp](https://square.github.io/okhttp/)、[Coil](https://coil-kt.github.io/coil/) 与 [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) 开源社区。

## License

本项目基于 [MIT License](./LICENSE) 开源。
