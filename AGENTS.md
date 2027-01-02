# SpineMsg Agent 指南

本文是接入 [EXPFAL/SpineMsg](https://github.com/EXPFAL/SpineMsg) 的 AI Agent 共用宪章。路径、命令、约束与版本号以当前仓库代码为准。`docs/PRD.md`、`docs/SCAFFOLD.md` 含云娅记账历史口径，与代码或 `README.md` 冲突时，以代码与 `README.md` 为准。

当前版本：**1.0.6**（`versionCode 7`）。默认分支：`main`。

---

## 1. 项目概述

SpineMsg 是面向个人日常与学生场景的 Android 原生离线记账应用，前身为 [Yunayu-Bookkeeping（云娅记账）](https://github.com/EXPFAL/Yunayu-Bookkeeping) `2.1.0`。

- 产品名：`SpineMsg`（`app/src/main/res/values/strings.xml`）
- 安装包名：`com.expfal.spinemsg.app`（`app/build.gradle.kts` 的 `applicationId`）
- 代码命名空间与包名仍沿用历史前缀 `com.expfal.yunayu.*`，各模块 `namespace` 分别为 `com.expfal.yunayu.app` / `.ui` / `.data`
- 系统范围：`minSdk 26` · `compileSdk 34` · `targetSdk 34` · JVM 17
- 技术栈：Kotlin `2.3.21` · AGP `8.13.2` · Gradle Wrapper `8.13` · Jetpack Compose（BOM `2025.02.00`）· Material 3 · Hilt `2.57.2` · Room `2.8.4`（KSP）· DataStore · WorkManager · Glance
- 版本号唯一来源：[`gradle/libs.versions.toml`](gradle/libs.versions.toml)。模块脚本禁止散落硬编码版本号（`:data` 单测用的 `org.json:json:20240303` 为已知例外，新增依赖仍须走版本目录）
- 架构：Clean Architecture + MVVM。依赖方向只能向内：`:app` → `:ui` / `:data` / `:domain`，`:ui` 与 `:data` 只依赖 `:domain`

七个平级页面由左侧竖脊切换：`览 / 流 / 记 / 统 / 资 / 签 / 备`（`SwissNavDestination`）。

---

## 2. 不可违背的工程红线

以下约束对任何 Agent、任何 Issue、任何“临时方便”一律生效。触及红线的改动不得提交。

1. **零网络权限。** [`app/src/main/AndroidManifest.xml`](app/src/main/AndroidManifest.xml) 只允许 `VIBRATE` 与 `POST_NOTIFICATIONS`。禁止引入 `INTERNET`、`ACCESS_NETWORK_STATE` 或任何联网、遥测、云同步、账号、广告、在线 AI / LLM / OkHttp 能力。
2. **数据完全离线本地化。** 账本落在本机 Room（库文件名 `yunayu.db`）与 DataStore。`android:allowBackup="false"`。禁止把账本、偏好或备份上传到任何远端。
3. **金额全链路使用 `Long` 分。** 领域模型、Room 列（如 `amount_cents`）、预算 DataStore 键 `monthly_budget_cents`、备份 JSON 字段一律以「分」存储与计算。展示层再格式化为元。禁止用 `Float` / `Double` 做金额存储或累计。键盘两段四则运算可用 `BigDecimal` 求值，落库前必须回到 `Long` 分（见 `MoneyAmount`、`AmountInput`）。
4. **兼容旧版云娅记账 JSON 备份。** JSON 内部格式标识必须保持 `yunayu-backup`、`formatVersion = 1`（`LedgerBackup`）。导入接受 `dbVersion` ∈ `[7, 11]`。导出文件名可以是 `spinemsg-backup-*.json`，不得改掉旧格式标识，否则旧备份无法导入。
5. **独立包名。** `applicationId` 必须保持 `com.expfal.spinemsg.app`，以便与旧版「云娅记账」共存。禁止改回 `com.expfal.yunayu.app`。
6. **用户数据不可丢。** Room 禁止 `fallbackToDestructiveMigration`。Schema 变更必须递增 `version`、编写显式 `Migration`、导出 schema，并补迁移测试。
7. **密钥与本地配置不入库。** `local.properties`、`*.jks`、`*.keystore`、APK/AAB 已被 `.gitignore` 排除。禁止把签名材料、密码、keystore 内容写入仓库、Issue、PR 或日志。
8. **范围红线（保持不做）：** 多成员 / 共享记账、商家 / 项目管理、人情礼簿、多币种 / 汇率、云同步 / 账号、Web / 小程序、恢复已移除的在线 AI。

权限与 Manifest 变更必须同步核对合并后的最终 Manifest，确认仍无网络权限。

---

## 3. 模块架构与依赖边界

模块在 [`settings.gradle.kts`](settings.gradle.kts) 中声明：`:app`、`:ui`、`:data`、`:domain`。

| 模块 | 职责 | 允许依赖 | 禁止事项 |
| --- | --- | --- | --- |
| `:domain` | 纯 Kotlin：领域模型、Repository 接口、UseCase、备份编解码、金额解析 | 仅 Kotlin stdlib + `kotlinx-coroutines-core` | 禁止 Android / AndroidX / Compose / Room / Hilt；禁止依赖其他模块 |
| `:data` | Room Entity / DAO / `YunayuDatabase`、Repository 实现、DataStore、Hilt 装配 | `:domain`、Room、DataStore、Hilt | 禁止依赖 `:ui` 或 `:app`；禁止把界面逻辑写入 Repository |
| `:ui` | Compose 屏幕、ViewModel、瑞士主题 Token、自绘组件 | `:domain`、Compose BOM、lifecycle、Hilt | 禁止依赖 `:data` 或 `:app`；禁止直接访问 Room / DataStore；只面向 `:domain` 接口 |
| `:app` | `YunayuApplication`、`MainActivity`、通知 Worker、Glance 小组件、快捷磁贴、SAF 自动备份、模块组装 | `:ui`、`:data`、`:domain` | 禁止把业务规则只写在 Application / Activity；系统能力（通知、小组件、SAF、WorkManager）放这里 |

补充约定：

- `:ui` 源码中不得出现 `com.expfal.yunayu.data`。
- `:domain` 主源码不得出现 `android.*`。
- Room 与 Hilt 编译器走 KSP，禁用 kapt。
- 新增注解处理器或 KSP 依赖时，复核根脚本 [`build.gradle.kts`](build.gradle.kts) 对 `kotlin-metadata-jvm` 的 force（当前与 Kotlin 同为 `2.3.21`）。
- Compose 依赖一律经 BOM，不写单个 Compose 版本号。
- 命名：`{Feature}Screen` / `{Feature}ViewModel` / `{Feature}Repository` / `{Feature}RepositoryImpl` / `{Feature}Entity` / `{Verb}{Noun}UseCase`。

关键路径：

- 领域：`domain/src/main/kotlin/com/expfal/yunayu/domain/`
- 数据：`data/src/main/kotlin/com/expfal/yunayu/data/`
- 界面：`ui/src/main/kotlin/com/expfal/yunayu/ui/`
- 组装：`app/src/main/kotlin/com/expfal/yunayu/app/`

---

## 4. 瑞士网格 × 气泡流视觉与交互规范

视觉实现以 `:ui` 主题层为准，禁止另起一套颜色、字体或图标体系。

### 4.1 骨架

- 页面骨架：[`SwissSpineScaffold`](ui/src/main/kotlin/com/expfal/yunayu/ui/component/SwissSpineScaffold.kt)
- 左侧竖脊宽度：`YunayuDimens.spineWidth = 48.dp`，墨黑建筑脊柱；顶部 ISO 周标（如 `W52`）
- 导航分组：高频 `览 / 流 / 记 / 统`，配置 `资 / 签 / 备`
- 取消传统底部导航栏。新页面必须挂入这 7 个平级入口或现有页内流程，禁止加回底栏

### 4.2 主题 Token

- 色板：[`SwissPalette`](ui/src/main/kotlin/com/expfal/yunayu/ui/theme/SwissPalette.kt)
- Token 聚合与 `LocalYunayuTokens`：[`SwissTokens`](ui/src/main/kotlin/com/expfal/yunayu/ui/theme/SwissTokens.kt)
- 入口：`YunayuTheme.tokens`（`colors` / `typography` / `shapes` / `dimens`）
- 浅色纸阶 + 墨黑 + 唯一强焦点荧光黄 `Volt = #D9FF00`；浅底荧光黄区块必须叠加 `VoltStroke`
- 超支使用信号红 Token（`alertInk` 等），在「览」页原地调制，不靠随意新颜色
- 界面取色、字号、圆角、描边优先走 Token，禁止在屏幕里散落魔法色值

当前运行态：[`MainActivity`](app/src/main/kotlin/com/expfal/yunayu/app/MainActivity.kt) 以 `YunayuTheme(darkTheme = false)` 锁定浅色；`HomeScreen` 传入 `showThemeToggle = false`。暗黑 Token 仍保留在主题层。未接到明确需求时，不要重新打开深色模式或竖脊主题开关。

### 4.3 字体与数字

- 零外部字体依赖：只用 `FontFamily.SansSerif` 与 `FontFamily.Monospace`。禁止引入 `res/font`、下载字体或第三方字体包
- 金额与指标启用 `fontFeatureSettings = "tnum"`
- 金额与单位并列时使用 `alignByBaseline()`

### 4.4 气泡三态

实现见 [`LedgerBubble`](ui/src/main/kotlin/com/expfal/yunayu/ui/component/LedgerBubble.kt)：

- 支出：左对齐 · 白底灰框 · 左下锐角（`bubbleExpense`）
- 收入：右对齐 · 墨黑底荧光黄金额 · 右下锐角（`bubbleIncome`）
- 转账：居中 · 暖灰底 · 对称圆角（`bubbleTransfer`）；预览态可用虚线框

「记」页使用 4×4 浅色瑞士建筑键盘 [`SwissKeypad`](ui/src/main/kotlin/com/expfal/yunayu/ui/component/SwissKeypad.kt)：格高 `52.dp`、缝隙 `1.dp`，右下跨两行荧光黄 `↑ 发出`。

### 4.5 图标

- 分类图标在 [`CategoryDot.kt`](ui/src/main/kotlin/com/expfal/yunayu/ui/component/CategoryDot.kt) 用 Compose Canvas 自绘
- 规格：26 枚 `CategoryGlyph`，24×24 归一化，线宽 `1.6.dp`，`StrokeCap.Square` + `StrokeJoin.Miter`
- 禁止改回 emoji 主视觉，禁止引入外部图标字体或 Material Icons 替换这套建筑线性图标

---

## 5. Room 数据库 Schema 与迁移规范

数据库定义：[`YunayuDatabase`](data/src/main/kotlin/com/expfal/yunayu/data/local/YunayuDatabase.kt)  
装配与外键强制：[`DatabaseModule`](data/src/main/kotlin/com/expfal/yunayu/data/di/DatabaseModule.kt)  
导出 schema：[`data/schemas/com.expfal.yunayu.data.local.YunayuDatabase/`](data/schemas/com.expfal.yunayu.data.local.YunayuDatabase/)

当前 **schema v11**，`exportSchema = true`。已导出：`1.json`–`7.json`、`10.json`、`11.json`。`8.json` / `9.json` 未导出，对应旧机分支由 `MIGRATION_7_10` / `MIGRATION_8_10` / `MIGRATION_9_10` 兜底。

当前表：

| 表 | Entity | 要点 |
| --- | --- | --- |
| `accounts` | `AccountEntity` | 名称唯一；`initial_balance_cents` |
| `tags` | `TagEntity` | 自引用外键 `parent_id`，删除 CASCADE；`(parent_id, name)` 唯一 |
| `transactions` | `TransactionEntity` | `amount_cents`；`tag_id` / `account_id` 删除 SET NULL |
| `transfers` | `TransferEntity` | 两端账户非空外键，删除账户 CASCADE |
| `reports` | `ReportEntity` | 历史快照表，保留以兼容备份；金额字段为分 |
| `subscriptions` | `SubscriptionEntity` | v11 起含可选 `tag_id`、`default_account_id` |

月度预算走 DataStore（`budget_prefs` / `monthly_budget_cents`），不落 Room。

已注册 Migration：`1→2`、`2→3`、`3→4`、`4→5`、`5→6`、`6→7`、`7→10`、`8→10`、`9→10`、`10→11`。打开数据库时强制开启 SQLite 外键。

### 变更 schema 时必须同时完成

1. 将 `YunayuDatabase` 的 `version` 加一，并同步 `LedgerBackup.CURRENT_DB_VERSION`。
2. 新增显式 `Migration(n, n+1)`，在 `DatabaseModule` 注册；迁移 SQL 的列名、类型、非空、默认值、列顺序、外键、索引必须与 Room 导出 schema 一致。
3. 迁移整体包在 `beginTransaction` / `setTransactionSuccessful` / `endTransaction` 中，避免半迁移状态。旧机可能缺列或缺表时，沿用现有 `ensure*` 幂等写法。
4. 构建后把新的 `data/schemas/.../<version>.json` 提交入库。
5. 在 [`MigrationTest`](data/src/androidTest/kotlin/com/expfal/yunayu/data/local/MigrationTest.kt) 增加对应 `migrateXToY_*` 用例，用 `MigrationTestHelper.runMigrationsAndValidate` 校验，并断言旧数据仍在。现有用例覆盖 `1→2` … `6→7`、`7→10`、`9→10`、`10→11`；`8→10` 已注册但尚无独立测试，新增该路径相关变更时应补上。
6. 若备份字段有变：同步 `LedgerBackup`、`LedgerBackupCodec`、`ImportBackupUseCase`，并保持对旧版 `yunayu-backup` 的导入兼容。`dbVersion` 高于当前 schema 必须拒绝。
7. 禁止 destructive migration，禁止只改 Entity 不写 Migration。

种子数据单一来源：支出根类与叶子见 `ExpenseSeedTags`，收入体系见 `IncomeTags`，预置账户见 `AccountPresets`。首次建库种子在 `YunayuDatabase.seedCallback()`，存量补齐走对应 `Ensure*UseCase`。

---

## 6. 本地与 CI 验证门禁

环境：**JDK 17**、**Android SDK 34**。在仓库根目录创建不入库的 `local.properties`，设置 `sdk.dir=...`。

Linux / macOS / CI 使用 `./gradlew`；Windows 使用 `.\gradlew.bat`。下列命令以 Unix wrapper 书写。

### 6.1 本地必跑

```bash
# 单元测试（:domain / :data / :ui 的 JVM 测试）
./gradlew test

# Kotlin 风格门禁（全模块 ktlint 0.50.0）
./gradlew ktlintCheck

# Debug 包
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

# Release 包（R8 minify + shrinkResources；未配置签名时产出未签名包，可供冒烟）
./gradlew :app:assembleRelease
# 产物：app/build/outputs/apk/release/app-release.apk

# 编译仪器测试包（无设备也可跑）
./gradlew :data:assembleDebugAndroidTest

# Room 迁移与 Repository 仪器测试（需 API 34 设备或模拟器）
./gradlew :data:connectedDebugAndroidTest
```

建议在提交前一次跑完与 CI 对齐的集合，并额外打出 Debug 包：

```bash
./gradlew test ktlintCheck :app:assembleDebug :app:assembleRelease :data:assembleDebugAndroidTest
```

有设备时再跑：

```bash
./gradlew :data:connectedDebugAndroidTest
```

本地正式签名：在 `local.properties` 或同名环境变量中配置 `YUNAYU_RELEASE_KEYSTORE_FILE`、`YUNAYU_RELEASE_KEYSTORE_PASSWORD`、`YUNAYU_RELEASE_KEY_ALIAS`、`YUNAYU_RELEASE_KEY_PASSWORD` 后再执行 `assembleRelease`。Debug 签名可选 `YUNAYU_KEYSTORE_*`。

### 6.2 GitHub Actions（[`.github/workflows/ci.yml`](.github/workflows/ci.yml)）

触发：`push` 到 `main`、指向 `main` 的 `pull_request`、`v*` tag、`workflow_dispatch`、每周日 02:00 UTC 定时。

| Job | 何时跑 | 实际命令 |
| --- | --- | --- |
| `test` | 每次触发 | `./gradlew test ktlintCheck :app:assembleRelease :data:assembleDebugAndroidTest --no-daemon` |
| `android-test` | `workflow_dispatch`、每周定时、`v*` tag | API 34 模拟器上 `./gradlew :data:connectedDebugAndroidTest --no-daemon` |
| `release` | `v*` tag，且依赖前两 job | 从 Secrets 恢复 keystore 后 `:app:assembleRelease`，发布 `spinemsg-<versionName>-release.apk` |

注意：

- 指向 `main` 的 PR **会跑** `test` job，**不会跑** 模拟器 `android-test`。改了 Room schema 或 `:data` 仪器测试时，作者合并前仍须在本地或手动 `workflow_dispatch` 跑通 `connectedDebugAndroidTest`。
- 发版 Secrets：`YUNAYU_RELEASE_KEYSTORE_B64`、`YUNAYU_RELEASE_KEYSTORE_PASSWORD`、`YUNAYU_RELEASE_KEY_ALIAS`、`YUNAYU_RELEASE_KEY_PASSWORD`。缺任一密钥时 CI 拒绝发布未签名包。
- 发版由推送 `v*` tag 触发，不要在功能 PR 里改 tag 或手工上传未走该流程的正式包。

`ktlintCheck` 失败时先格式化再提交，不要靠关闭规则过门禁。

---

## 7. 多 Agent 协作与 GitHub 工作流

作者 **EXPFAL** 通过 GitHub 串联两名 Agent：

| 角色 | 职责 |
| --- | --- |
| **Google Antigravity** | 主力编码与本地 / 远程开发：读 Issue、建分支、改代码、跑本地门禁、开 PR、按审查意见修补 |
| **Leader M4** | 需求拆解、Issue 撰写、PR 红线审查、发版整理（版本号、tag、Release 说明、迁移与备份兼容核对） |

二者都以本文、当前代码和对应 Issue 为共同依据。意见冲突时先停在 PR 讨论，由 EXPFAL 裁定。

### 7.1 标准流程

1. **Issue 拆解（Leader M4）**  
   一个 Issue 只覆盖一条可验收的需求。写清：目标、非目标、触及模块、是否动 schema / 备份 / 权限 / 视觉 Token、验收命令。红线相关项必须显式写出。
2. **功能分支（Google Antigravity）**  
   从最新 `main` 拉出分支。分支名用小写短横线，例如 `feat/overview-income-bar`、`fix/backup-import-v7`。禁止直接向 `main` 推送功能提交。
3. **实现与自测**  
   只改 Issue 范围内的文件。跑第 6 节门禁。Schema 变更必须带 Migration、导出 JSON 与 `MigrationTest`。
4. **Pull Request**  
   PR 指向 `main`。仓库目前没有 `.github/PULL_REQUEST_TEMPLATE.md`，说明里至少写：
   - 对应 Issue
   - 变更摘要（做了什么、明确没做什么）
   - 红线核对：权限 / 金额类型 / 离线 / 备份兼容 / 包名 / 模块依赖
   - 若改 UI：Token、竖脊、气泡三态、等宽数字、自绘图标是否仍成立
   - 若改 schema：旧 version → 新 version、Migration 名、新增测试名、是否已跑 `connectedDebugAndroidTest`
   - 本地实际跑过的命令与结果
5. **审查（Leader M4）**  
   按下方清单做红线审查。不通过则在 PR 评论列出必须修改项；Antigravity 在同一分支修补，不另开无关 PR。
6. **合并与发版（EXPFAL / Leader M4）**  
   CI `test` job 通过且审查通过后合并。发版时更新 `app/build.gradle.kts` 的 `versionCode` / `versionName`，推送 `v*` tag，由 CI 产出签名 APK。

### 7.2 Conventional Commits（中文说明）

提交信息格式：

```text
<type>: <中文摘要>
```

常用 `type`：`feat`、`fix`、`docs`、`refactor`、`test`、`chore`、`perf`。摘要用简体中文，说明用户可感知的结果。仓库现有风格示例：

```text
feat: 发布 SpineMsg 1.0.1，支出权重自适应排布与览页日节奏/收入交互闭环
docs: 新增 AGENTS.md 作为多 Agent 共用开发宪章
```

一次提交只做一件事。禁止把密钥、本地路径或无关格式化塞进功能提交。

### 7.3 PR 审查清单

合并前逐项确认，任一项失败即退回：

- [ ] 最终 Manifest 仍只有 `VIBRATE` 与 `POST_NOTIFICATIONS`，没有 `INTERNET`
- [ ] `applicationId` 仍为 `com.expfal.spinemsg.app`
- [ ] 金额存储、计算、备份字段仍为 `Long` 分
- [ ] 无新增网络、账号、云同步、遥测依赖
- [ ] `:domain` 仍无 Android 依赖；`:ui` 仍不依赖 `:data`
- [ ] 版本号仍集中在 `gradle/libs.versions.toml`（已知 `org.json` 测试例外除外）
- [ ] UI 仍走 `LocalYunayuTokens`、48dp 竖脊、气泡三态、`tnum`、自绘分类图标、无外部字体
- [ ] 未擅自恢复深色模式开关
- [ ] 若改 Room：version 递增、Migration 已注册、schema JSON 已导出、`MigrationTest` 已覆盖、未使用 destructive fallback
- [ ] 若改备份：仍识别 `yunayu-backup`，旧版云娅 JSON 可导入，过高 `dbVersion` 被拒绝
- [ ] `./gradlew test ktlintCheck :app:assembleRelease :data:assembleDebugAndroidTest` 可通过
- [ ] 未提交 `local.properties`、keystore、APK 或密钥

### 7.4 Agent 工作方式

- 先读本文，再读 Issue，再读将改动的源文件；不要凭记忆编造路径或版本。
- 保持变更聚焦。文档任务不顺手改产品代码；功能任务不顺手重写无关模块。
- 不提交无法在本地复现的“应该能过”的改动。
- 不在 Issue / PR 中粘贴签名密码或 keystore。
- 发现本文与代码不一致时，先改代码所依据的事实，再开文档 PR 修正本文，并在 PR 中指出差异。
