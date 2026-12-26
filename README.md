# Komi Store · IPA 增强版（KomiStore-IPA）

基于 [komi-store/komi-store](https://github.com/komi-store/komi-store)（Apache-2.0 协议）的 **Android 端二次开发版本**。在保留 Komi Store 原有「GitHub 开源应用商店」能力的基础上，新增了 **IPA 专区**：在 GitHub 上检索包含 iOS `.ipa` 安装包的项目，并一键通过系统浏览器打开 IPA 下载直链。

> 本应用本身是 Android 应用，不能安装到 iPhone / iPad 上；「IPA 专区」指的是在 Android 手机上发现、检索并下载 GitHub 上公开的 `.ipa` 文件。

## 新增功能（相比上游）

- **底部导航新增「IPA」专区**：Explore → IPA → Top Charts → Library → Profile
- **IPA 项目检索**：GitHub 搜索（匹配仓库名称、描述、Topics，包含 Fork，排除已归档仓库），并逐个仓库验证三类来源：
  - Release 资产中的 `.ipa`
  - 源码树中的 `.ipa`
  - README 中的 IPA 直链
- **榜单与搜索**：默认按 Stars 热门排序，可切换「最近更新」「最新发布」；顶栏关键词搜索；分页加载
- **卡片信息**：复用现有卡片样式，增加 IPA 来源标签（Release / Source / Readme，可多个）与下载图标
- **IPA 候选列表**：点卡片下载图标（或详情页「Download IPA」主按钮）弹出候选列表，显示文件名、来源、版本/日期、大小，点任意一条用系统浏览器打开 IPA 直链
- **详情页 iOS 支持**：当仓库没有可用 APK 但存在 iOS 构建时，主按钮变为「Download IPA」；「全部平台」选择器增加 iOS 分组
- **Search 页 iOS 平台**：Search 页选择 iOS 平台后，与 IPA 专区共用同一套检索与候选逻辑
- **登录门禁**：IPA 专区需要登录 GitHub 后使用，未登录时显示登录引导且不发起检索

## 截图

| IPA 榜单 | IPA 候选列表 | 详情页「Download IPA」 | Search 页 iOS 平台 |
| --- | --- | --- | --- |
| ![](docs/screenshots/ipa-list.png) | ![](docs/screenshots/ipa-candidates.png) | ![](docs/screenshots/ipa-details.png) | ![](docs/screenshots/ipa-search-ios.png) |

## 下载安装

前往 [Releases](../../releases/latest) 页面下载 APK，每个版本提供 5 个包：

| 架构 | 适用设备 |
| --- | --- |
| `arm64-v8a` | 绝大多数现代 Android 手机（推荐） |
| `armeabi-v7a` | 32 位 ARM 老设备 |
| `x86_64` | 64 位 x86 模拟器 |
| `x86` | 32 位 x86 模拟器 |
| `universal` | 通用包，不确定 CPU 架构时使用，体积最大 |

系统要求：Android 8.0（API 26）及以上。安装时如提示「未知来源应用」，请在系统设置中允许对应安装来源。

### 使用方法

1. 打开应用，在 Profile 页 / IPA 页登录 GitHub
2. 底部切到「IPA」：浏览榜单或直接搜索关键词
3. 点卡片右下角下载图标，或进入详情页点「Download IPA」，在候选列表里选择要下载的 `.ipa`
4. 应用会拉起系统浏览器打开该 `.ipa` 的下载直链
5. 下载得到的 `.ipa` 需自行使用 AltStore、Sideloadly、TrollStore 等工具签名并安装到 iOS 设备，本应用不提供 IPA 签名与安装功能

## 从源码构建

环境要求：JDK 17 及以上（Android Studio 自带 JBR 即可）、Android SDK（compileSdk 37）。

```bash
# Debug 包（未配置签名时可直接构建）
./gradlew :androidApp:assembleDebug
```

Debug 产物位于 `androidApp/build/outputs/apk/debug/androidApp-debug.apk`。

### Release 签名构建

1. 生成签名 keystore（仓库已通过 `.gitignore` 忽略 `*.jks` / `keystore/`）：

```bash
keytool -genkeypair -v -keystore keystore/komi-release.jks -alias komi \
  -keyalg RSA -keysize 2048 -validity 10000
```

2. 在项目根目录创建 `keystore.properties`（同样已被 `.gitignore` 忽略，请勿提交）：

```properties
storeFile=keystore/komi-release.jks
storePassword=你的密码
keyAlias=komi
keyPassword=你的密码
```

3. 构建 Release 包：

```bash
./gradlew :androidApp:assembleRelease
```

产物位于 `androidApp/build/outputs/apk/release/`，包含 `arm64-v8a`、`armeabi-v7a`、`x86`、`x86_64` 四个分包以及 `universal` 通用包。

### Release 签名证书

SHA-256：

`8E:8C:5C:09:DC:3C:7C:64:E8:1A:A6:40:53:92:C9:D6:86:D8:3C:08:88:FA:37:BD:82:31:1A:74:21:DD:B1:8A`

## 许可证

本项目沿用上游的 [Apache License 2.0](LICENSE)。原始 Komi Store 的版权归上游项目作者所有；本仓库仅在其基础上新增 IPA 相关功能，并按 Apache-2.0 的要求保留原许可证与声明。

## 致谢

- [komi-store/komi-store](https://github.com/komi-store/komi-store) 及其全体贡献者

## 免责声明

IPA 专区仅索引 GitHub 上第三方公开发布的 `.ipa` 链接，不托管、不修改、不分发任何 IPA 文件。第三方下载内容的安全性、合法性及可用性由其发布者负责；下载和使用任何第三方 IPA 的风险由用户自行承担，请遵守所在地法律法规与相关软件许可协议。