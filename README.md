<p align="center">
  <img src="docs/assets/spinemsg-icon.svg" width="96" height="96" alt="SpineMsg" />
</p>

<h1 align="center">SpineMsg</h1>

<p align="center">
  <strong>1.0.3</strong> · 100% 离线 · 瑞士网格 × 气泡流 Android 原生记账<br />
  瑞士白黑 × 荧光黄 · 48dp 左黑竖脊 · 零网络权限，账本永远只留在你的手机里
</p>

<p align="center">
  <a href="https://github.com/EXPFAL/SpineMsg/releases/latest"><img src="https://img.shields.io/github/v/release/EXPFAL/SpineMsg?style=flat-square&label=最新版本&color=0D0D0D&labelColor=D9FF00" alt="Latest release" /></a>
  <a href="https://github.com/EXPFAL/SpineMsg/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/EXPFAL/SpineMsg/ci.yml?branch=main&style=flat-square&label=CI&color=0D0D0D&labelColor=E8E8E1" alt="CI" /></a>
  <img src="https://img.shields.io/badge/Android-API%2026%2B-0D0D0D?style=flat-square&labelColor=E8E8E1" alt="Android API 26+" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-0D0D0D?style=flat-square&labelColor=E8E8E1" alt="Kotlin Compose" />
  <img src="https://img.shields.io/badge/离线-零网络权限-0D0D0D?style=flat-square&labelColor=D9FF00" alt="100% Offline" />
  <a href="./LICENSE"><img src="https://img.shields.io/badge/License-MIT-0D0D0D?style=flat-square&labelColor=E8E8E1" alt="MIT" /></a>
</p>

<p align="center">
  <a href="https://github.com/EXPFAL/SpineMsg/releases/latest"><strong>下载最新 APK</strong></a>
  ·
  <a href="#设计风格与核心亮点">设计亮点</a>
  ·
  <a href="#核心功能一览">核心功能</a>
  ·
  <a href="#从云娅记账迁移数据">迁移数据</a>
  ·
  <a href="#隐私承诺">隐私承诺</a>
  ·
  <a href="#快速开始">构建与测试</a>
</p>

---

## 关于 SpineMsg

**SpineMsg** 是一款面向个人日常与学生场景的 Android 原生离线记账应用，前身为 [Yunayu-Bookkeeping（云娅记账）](https://github.com/EXPFAL/Yunayu-Bookkeeping) `2.1.0`。

在完全保留纯离线架构与完整账本能力的基础上，SpineMsg 对视觉体系、导航骨架与记账交互进行了彻底重构——摒弃柔和模板感，以**瑞士白黑灰纸阶 + 荧光黄唯一强焦点 + 48dp 左黑竖脊 + IM 气泡记账流**重塑每一次打开与记录。

- **独立包名**：`com.expfal.spinemsg.app`，可与旧版「云娅记账」在手机上共存
- **无账号、无云端、无广告、零网络权限**

---

## 设计风格与核心亮点

1. **48dp 左黑竖脊 · 7 页平级导航**
   取消传统底部导航栏，左侧常驻墨黑建筑竖脊：顶部荧光黄 ISO 周标（如 `W52`），中部短线分隔高频区（`览 / 流 / 记 / 统`）与配置区（`资 / 签 / 备`），底部纯几何日/月图标一键切换浅色纸阶与暗黑炭纸模式。
2. **IM 气泡流 · 三态一眼分辨**
   「流」页按对话时间顺序自上而下展开（默认锚定最新记录），通过**对齐方向 + 切角方向 + 黑白黄反差**区分资金流向：
   - **支出**：左对齐 · 纯白底灰框 · 左下锐角
   - **收入**：右对齐 · 墨黑底荧光黄金额 · 右下锐角
   - **转账**：居中对齐 · 暖灰底（预览态为虚线框）· 对称圆角
3. **实时气泡预览 × 4×4 浅色瑞士建筑键盘**
   「记」页上方实时渲染即将发出的账目气泡，备注框紧贴气泡下方（呼出系统软键盘仅覆盖下方数字区，消除画面抬升与抖动）；底部为 `1dp` 缝隙的 4×4 网格键盘（左下自定义时间、右下跨两行荧光黄 `↑ 发出`）。
4. **7:5 报刊头栏 + 支出权重块 + 原地超支调制**
   「览」页采用 7:5 非对称报刊头栏（左本周可花主数 / 右 7 天日节奏柱图）与按占比排布的支出权重矩阵；预算超支时不弹框、不跳转，原地切入高对比瑞士信号红主块提醒。
5. **极限密度统计 & 反色分段虚线均值线**
   「统」页提供近 6 期 / 全年 12 月趋势柱图，均值参考线自动反色分段渲染（浅底与荧光黄柱上为墨黑虚线，黑柱内裁切为白虚线）；辅以 4 档灰度+荧光黄大类堆叠条、细线大额 Top 列表与极简 `¥0` 空态。
6. **单色建筑线性图标 & 全站等宽数字**
   自绘 26 枚 24×24 归一化 `1.6dp` 方头尖角线性矢量分类图标；零外部字体依赖，所有金额与指标统一开启 `tnum` 等宽数字与 `alignByBaseline()` 基线对齐。

---

## 核心功能一览

| 模块 | 能力 |
| --- | --- |
| **览 · 总览** | 7:5 报刊头栏（本周可花 / 超支原地信号红 / 7 天日节奏）、支出权重矩阵、本周收入条与可展开「持有资金」抽屉 |
| **流 · 流水** | 对话顺序气泡流水（默认定位最新）、底部 `+` 展开筛选浮卡（类型 / 时间 / 账户 / 标签 / 批量整理）、备注搜索与一键回到底部 |
| **记 · 极速记账** | 支出 / 收入 / 转账三态实时气泡预览、锚定账户浮卡、横向分类直选、防抖动备注栏、4×4 建筑键盘与自定义时间 |
| **统 · 统计** | 周 / 月 / 年实时聚合、反色分段均值线趋势柱图、支出大类堆叠构成与精准下钻、本期大额 Top 列表与精修空态 |
| **资 · 账户与订阅** | 分段合并「账户管理」与「订阅开支」，支持期初余额汇总、转账不计入收支、周期扣费推算、暂停、到期提醒与一键记账 |
| **签 · 标签管理** | 支出 4 大根类 + 独立收入根类，双栏索引图标选择器（零折叠展开），支持增删改名、删除影响面提示与拖拽排序 |
| **桌面与快捷入口** | Jetpack Glance 桌面小组件、长按图标 App Shortcuts（记一笔 / 看统计）与下拉控制中心快捷磁贴 |
| **备 · 备份与导出** | SAF 导出 / 导入整库 JSON 备份（`spinemsg-backup-*.json`，兼容旧版云娅备份）、每周自动本地备份（保留最近 5 份）与 CSV 流水导出 |

---

## 从「云娅记账」迁移数据

由于 SpineMsg 使用独立包名 `com.expfal.spinemsg.app`，**不会覆盖**旧版「云娅记账」，数据迁移仅需三步：

1. 在旧版「云娅记账」→「备份与恢复」中导出 JSON 备份文件。
2. 下载并安装 SpineMsg 最新 [Release APK](https://github.com/EXPFAL/SpineMsg/releases/latest)。
3. 在 SpineMsg 左侧竖脊打开「**备**」→ 选择刚才导出的 JSON 文件导入，即可无缝恢复全部账户、标签、收支、转账、订阅、预算与偏好设置。

> 若仍偏好旧版「奶油白 × 樱粉」风格，可继续访问已归档的旧仓库 [EXPFAL/Yunayu-Bookkeeping](https://github.com/EXPFAL/Yunayu-Bookkeeping/releases/tag/v2.1.0)。

---

## 隐私承诺

- **零网络权限**：[`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) 仅声明 `VIBRATE`（操作轻震动）与 `POST_NOTIFICATIONS`（可选的周日复盘与订阅到期提醒），**不包含 `INTERNET` 权限**。
- **完全本机存储**：所有账本数据保存在本机 Room 数据库与 DataStore 中，无登录、无遥测、无云同步。
- **数据自主掌控**：随时通过系统文件选择器导出 JSON 完整备份或 CSV 表格。

---

## 技术栈与架构

依赖版本统一由 [`gradle/libs.versions.toml`](gradle/libs.versions.toml) 管理。

- **语言与界面**：Kotlin · Jetpack Compose · Material 3 · 自绘 Canvas 建筑矢量图标 & `LocalYunayuTokens` 设计令牌
- **架构与存储**：Clean Architecture + MVVM · Hilt · Room（schema v11）· DataStore · WorkManager · Jetpack Glance
- **模块划分**：`:app`（组装与启动）→ `:ui`（瑞士 UI、主题 Token、ViewModel）/ `:data`（Room、DataStore、备份与装配）→ `:domain`（纯 Kotlin 领域模型与用例）
- **金额精度**：全链路统一以「分」（`Long`）存储与计算，杜绝浮点误差
- **系统范围**：`minSdk 26` · `targetSdk 34` · `JVM 17` · `applicationId com.expfal.spinemsg.app`

---

## 快速开始

环境要求：**JDK 17** 与 **Android SDK 34**。

```bash
git clone https://github.com/EXPFAL/SpineMsg.git
cd SpineMsg
# 在根目录创建 local.properties 并设置 sdk.dir=...

./gradlew.bat assembleDebug
# 输出：app/build/outputs/apk/debug/app-debug.apk
```

日常使用推荐直接从 [Releases](https://github.com/EXPFAL/SpineMsg/releases/latest) 下载正式 R8 签名版 `spinemsg-*-release.apk`（后续正式版支持直接覆盖更新）。本地在 `local.properties` 配置 `YUNAYU_RELEASE_*` 属性（或同名环境变量）后执行 `./gradlew.bat assembleRelease` 即可产出已签名的正式包。

### 测试与检查

```bash
./gradlew.bat test ktlintCheck :app:assembleDebug :app:assembleRelease :data:assembleDebugAndroidTest
./gradlew.bat :data:connectedDebugAndroidTest   # 需连接设备或模拟器
```

CI 每次推送与 PR 均执行单元测试、`ktlintCheck`、R8 Release 冒烟构建与测试包编译；发版 tag、每周定时及手动触发时会在 API 34 模拟器上实跑 `:data:connectedDebugAndroidTest`（含 Room v1 → v11 迁移回归）。

---

## 发布与版本状态

- **当前版本**：**1.0.3**（`versionCode 4`）
- **发布流程**：推送 `v*` tag 后由 GitHub Actions CI 自动构建并发布正式 R8 签名 APK（需 Secrets：`YUNAYU_RELEASE_KEYSTORE_B64`、`YUNAYU_RELEASE_KEYSTORE_PASSWORD`、`YUNAYU_RELEASE_KEY_ALIAS`、`YUNAYU_RELEASE_KEY_PASSWORD`）

---

## 许可证

[MIT](LICENSE) · Copyright (c) 2026 EXPFAL
