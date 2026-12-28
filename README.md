<div align="center">
  <img src="./assets/splash-icon.png" alt="Just Seen Icon" width="108" height="108" />
  <h1>Just Seen</h1>
  <p><strong>极简深色、离线优先的个人电影与剧集观影记录 Android 应用</strong></p>
  <p>A minimalist, pure-dark, offline-first personal movie &amp; TV series watch log for Android, built with <a href="https://blood-lang.org">Blood</a> and <a href="https://github.com/erkamyaman/blood-native">Blood Native</a>.</p>
  <p>
    <a href="./LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" /></a>
    <img src="https://img.shields.io/badge/Platform-Android%209%2B%20(arm64--v8a)-3DDC84.svg" alt="Platform: Android 9+" />
    <img src="https://img.shields.io/badge/Versioning-UTC%20CalVer-black.svg" alt="Versioning: UTC CalVer" />
  </p>
</div>

---

## 核心特性

- **只记「看过」，极致精简**：没有星级评分、短评、想看清单或社交信息流；每部作品只记录**观影日期**（具体日期 `YYYY-MM-DD` 或「未知日期」），剧集支持按季 / 篇名分别记录。
- **纯黑高对比海报墙 & 全 App 统一快速滑动轴**：首页默认 3 列海报墙，可一键切换时间轴视图；支持 `全部 / 电影 / 剧集` 一级切换 + 动态二级类型筛选；全 App 所有纵向页面统一关闭系统默认滚动条，改用右侧自绘极简可拖动快速滑动轴（海报墙带年月胶囊、滚动页带进度百分比），点击顶部标题平滑回顶。
- **原产国高赞高清海报优先**：自动按作品原产国语言（`original_language`）从 TMDB 挑选高赞高清原版海报，兼顾精致度与全 App 视觉统一。
- **直觉化统一搜片入口**：输入关键词实时过滤本地已看记录（支持空格多词 AND 匹配，覆盖片名、原名、导演/主创、年份、观影日期与季名），按需一键检索 TMDB 录入新片；已看过条目直达本地详情，返回时保留原搜索词与结果且不抢弹键盘。
- **离线优先、本地隐私**：标记后立即将元数据快照存库并后台缓存海报到本地磁盘；无账号、无遥测、无云端同步，仅提供本地 **JSON 一键导入 / 导出**备份；支持编辑页原地「重新匹配 TMDB 资料」应对条目变更或合并。
- **观影报告与 9:16 长图导出**：支持按本月 / 本年 / 全部统计片量、观看次数、分级优雅时长换算、类型分布、高频导演/主创与年代分布；「精选海报墙」默认采用 4 维贝叶斯口碑与多样性评选，也支持自由挑选与排序（按周期独立保存），并静默保鲜评分与自动修复失效条目；一键导出 1080×1920 深色极简高清长图到手机相册。
- **大字体与窄屏友好**：按系统 `font_scale` 自适应时间轴行高与顶栏控件尺寸，适配窄屏不折行错位，并配备极简恶搞风「脑洞爆米花」自适应图标、Android 13+ 系统单色主题图标与无缝深色启动页。

---

## 下载与安装

1. 前往本仓库的 [Releases](https://github.com/DE5DES/just-seen/releases) 页面，下载最新版本的 `JustSeen-<version>-arm64-v8a.apk`（适用于绝大多数现代 Android 9+ 手机）。
2. （可选，推荐）校验安装包完整性：
   ```bash
   shasum -a 256 -c SHA256SUMS.txt
   ```
3. 在手机上安装 APK，打开后按下方教程填入你自己的 TMDB API Key 即可使用。

### 自动更新 / Obtainium

- **应用内静默检查**：Just Seen 启动后会静默检查最新版本（优先 `gh-pages` 的 `latest.json` 与 `cdn.jsdelivr.net`，均不可用时自动回退至 GitHub Releases API；每 24 小时最多检查一次，离线或失败零打扰）。检测到新版本时，仅在首页右上角设置图标显示极简圆点，可在「设置」底部点击版本号行查看更新说明、跳转浏览器下载或忽略当前版本；平时点击版本号行也可随时手动检查更新。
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
2. 在 **TMDB** 卡片的 `API Key` 输入框中粘贴刚才复制的密钥。
3. （可选）如果你所在网络无法直连 `api.themoviedb.org` 且未开启系统代理，可在下方的「自定义代理域名」填入你的 TMDB 反代域名（例如 `https://your-tmdb-proxy.example.com`）；如果手机已开代理或可直连，**留空即可**。
4. 点击 **保存**，返回首页点击 **搜片** 即可搜索电影与剧集。

> **隐私说明**：你的 TMDB API Key 仅保存在本机应用存储中，不会上传到任何第三方服务器；导出本地 JSON 备份时**不会**包含你的 API Key。

---

## 本地 JSON 备份格式

在「设置 → 备份」中可随时导出/导入本地 JSON 文件（默认文件名 `just-seen-backup-YYYY-MM-DD.json`）。备份文件仅包含你的观影记录与元数据快照，方便换机或长期归档，顶层结构如下：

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

- **对外版本号 / Git Tag / `versionName`**：`YYYY.MM.DD-HHMMZ`（例如 `2026.12.28-1710Z`，精确到 UTC 分钟，一目了然且单日多次发版不冲突）。
- **Android `versionCode`**：对应同一 UTC 时刻的 Unix 分钟整数（`floor(utcMs / 60000)`），满足 Android 32 位有符号整数严格递增约束。

---

## 从源码构建

### 环境要求

- Node.js 22+（实测 Node 24）
- JDK 17
- Android SDK（`compileSdk 37` / `targetSdk 36`）与 NDK `27.x`
- LLVM & LLD（macOS 可通过 `brew install llvm lld` 安装）
- [Blood](https://blood-lang.org) 编译器（`blood-native` 会自动校验并拉取锁定版本）

### 本地测试与打包步骤

```bash
git clone https://github.com/DE5DES/just-seen.git
cd just-seen

# 1. 安装依赖（postinstall 会自动应用 blood-native 补丁）
npm install

# 2. 运行 Blood 单元测试（无需连接真机）
npm test

# 3. 生成 Android 原生工程（Config Plugin 会自动注入 ReportExporter 原生模块）
npx expo prebuild --clean --platform android

# 4. 编译 arm64-v8a Release APK
cd android
./gradlew assembleRelease -PreactNativeArchitectures=arm64-v8a
```

生成的 APK 位于 `android/app/build/outputs/apk/release/app-release.apk`。

### 自定义 Release 签名（可选）

未配置正式签名时，本地编译会回退到 `debug.keystore` 方便快速测试。如需使用自己的正式签名密钥，可通过环境变量或在 `android/keystore.properties`（已被 `.gitignore` 忽略）中配置：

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
- 感谢 [Blood](https://blood-lang.org)、[Blood Native](https://github.com/erkamyaman/blood-native)、[Expo](https://expo.dev) 与 [React Native](https://reactnative.dev) 开源社区。

## License

本项目基于 [MIT License](./LICENSE) 开源。
