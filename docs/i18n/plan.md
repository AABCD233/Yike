# 英文本地化执行计划（下一步怎么做）

> 前置阅读：`docs/i18n/mapping.md`（第 1 批对照表）。
> 本批次只新建文件：`app/src/main/res/values-en/strings.xml` + 本目录两份文档，`app/src/main` 下的 `.kt` 与 `values/strings.xml` 一行未改。

## 0. 现状盘点

- 界面全部 Kotlin + Compose（Miuix），中文文案硬编码在代码里，总量约 **1250 处 / 87 个文件**。
- 已完成的第 1 批：5 个文件、**175 处**文案 → **136 条**英文资源（`setup_wizard_* / disclaimer_* / backup_* / licenses_* / me_* / common_*`）。
- 剩余约 **1075 处**，分布见第 1 节。
- 现有资源目录：`values/`（默认，模板遗留 91 条，**混有 7 条中文**）、`values-zh-rCN / zh-rHK / zh-rTW`、新增 `values-en/`。

> 遗留问题（建议尽快单独处理）：`values/strings.xml` 里 `tab_todo`、`tab_todoset`、`tab_lock`、`tab_stats`、`tab_countdown`、`tab_me`、`lock_accessibility_desc` 仍是中文。默认 locale 走 `values/`，所以**非中文系统的底栏现在就是中文**。要么把这 7 条改成英文，要么以后每批都往 `values-en` 补齐同名 key。不改的话，`values-en` 永远只是"补丁"，不是完整英文包。

## 1. 剩余文件（按域分组，数字为该文件含中文的字面量条数）

| 域 | 文件 | 处数 |
|---|---|---|
| 待办（首页） | `todo/AddTodoDialog.kt` / `todo/TodoScreen.kt` / `todo/TodoCard.kt` / `todo/TaskDetailDialog.kt` / `todo/QuadrantView.kt` / `component/TodoTxtImportDialog.kt` | 72 / 25 / 18 / 14 / 6 / 8 |
| 专注 | `focus/FocusScreen.kt` / `focus/FocusDialogs.kt` / `finish/FinishScreen.kt` / `breathe/BreatheScreen.kt` / `boost/BoostScreen.kt` / `boost/BoostDialog.kt` / `music/MusicScreen.kt` / `focussettings/FocusSettingsScreen.kt` | 57 / 7 / 7 / 21 / 16 / 11 / 14 / 16 |
| 锁机 | `lock/LockScreen.kt` / `lock/LockActiveScreen.kt` / `lock/LockFinishActivity.kt` / `locksettings/LockSettingsScreen.kt` / `guard/GuardActivity.kt` / `whitelist/WhitelistScreen.kt` / `whitelist/WhitelistOpenScreen.kt` / `service/LockOverlayService.kt` / `service/GuardService.kt` / `service/LockShield.kt` | 40 / 21 / 3 / 5 / 5 / 12 / 4 / 14 / 5 / 1 |
| 底栏 / 设置 / 权限 | `ui/MainActivity.kt` / `settings/SettingsMiuix.kt` / `settings/SettingsScreen.kt` / `tabsettings/TabSettingsScreen.kt` / `permission/PermissionScreen.kt` / `setup/PermissionSetupScreen.kt` / `about/AboutMiuix.kt` / `component/UpdateDialog.kt` / `component/ManualLogDialog.kt` / `component/BackEndGuideDialog.kt` / `component/miuix/YikeDialogs.kt` / `component/FilePickerDialog.kt` / `component/FolderPickerDialog.kt` / `component/SponsorDialog.kt` / `component/DateTimePickers.kt` / `ui/util/Notify.kt` | 20 / 10 / 1 / 15 / 32 / 20 / 6 / 10 / 10 / 11 / 5 / 4 / 5 / 4 / 2 / 11 |
| 统计 / 清单 / 倒数日 / 历史 | `stats/StatsScreen.kt` / `todoset/TodoSetScreen.kt` / `countdown/CountdownScreen.kt` / `history/HistoryScreen.kt` / `component/CountdownRow.kt` / `component/ShareCardDialog.kt` | 55 / 49 / 55 / 11 / 13 / 24 |
| 应用集 / 其它界面 | `appsets/AppSetsScreen.kt` / `appsets/AppSetPickerScreen.kt` / `appsets/AppSetEditScreen.kt` / `crop/CropImageActivity.kt` | 21 / 17 / 14 / 5 |
| 数据层与后台文案 | `data/Quotes.kt` / `data/UpdateChecker.kt` / `data/Repeat.kt` / `data/Countdowns.kt` / `data/WebDav.kt` / `data/ScheduledLock.kt` / `data/AutoBackup.kt` / `data/Backup.kt` / `data/StorageStats.kt` / `data/FocusLook.kt` / `data/AodSettings.kt` / `data/MusicPlaylist.kt` / `data/AppSets.kt` / `service/ReminderService.kt` / `service/FloatingBubbleService.kt` / `receiver/ReminderReceiver.kt` / `receiver/ReminderJobService.kt` | 20 / 15 / 15 / 15 / 11 / 10 / 8 / 6 / 6 / 5 / 4 / 4 / 3 / 4 / 4 / 3 / 2 |

另：`ui/theme/`、`ui/util/AppInfo.kt`、`data/` 下多数文件里的中文只是注释，不需要翻译（注释保持中文，方便对照）。

## 2. 建议批次顺序（按界面使用频率）

原则：**用户每天都会看到的先做**（待办 → 专注 → 锁机），一次性页面后做（引导/备份已完成），后台通知与数据层最后做（量小但风险最高，需要改非 Compose 代码路径）。每批 5～8 个文件，能独立编译验证一次。

| 批次 | 范围 | 约处数 | 理由 |
|---|---|---|---|
| 第 2 批 | 待办域：`TodoScreen`、`AddTodoDialog`、`TodoCard`、`TaskDetailDialog`、`QuadrantView`、`TodoTxtImportDialog` | ~143 | 首页 tab，每天最先看到，且 `AddTodoDialog` 是最大单点（72 处） |
| 第 3 批 | 专注域：`FocusScreen`、`FocusDialogs`、`FinishScreen`、`BreatheScreen`、`BoostScreen`、`BoostDialog`、`MusicScreen`、`FocusSettingsScreen` | ~149 | 主流程页；`硬核模式/严格模式` 术语要和本批的 `setup_wizard_permission_usage_summary` 对齐 |
| 第 4 批 | 锁机域：`LockScreen`、`LockActiveScreen`、`LockFinishActivity`、`LockSettingsScreen`、`GuardActivity`、`Whitelist*`、`LockOverlayService`、`GuardService` | ~110 | 第三高频 tab + 全屏拦截页（含 Service 里的 toast/通知，坑多） |
| 第 5 批 | 底栏 + 我的二级页：`MainActivity`、`SettingsMiuix`、`TabSettingsScreen`、`PermissionScreen`、`PermissionSetupScreen`、`AboutMiuix`、公共对话框若干、`Notify.kt` | ~165 | 底栏 key 已存在（`tab_*`），顺手把 `values/` 的 7 条中文清掉 |
| 第 6 批 | 统计 / 清单 / 倒数日 / 历史：`StatsScreen`、`TodoSetScreen`、`CountdownScreen`、`HistoryScreen`、`CountdownRow`、`ShareCardDialog` | ~207 | 中频页；`ShareCardDialog` 是分享出去的图，文案要最后统一审一遍 |
| 第 7 批 | 应用集 + 裁剪 + 后台通知：`AppSets*`、`CropImageActivity`、`ReminderService`、`FloatingBubbleService`、`receiver/*` | ~105 | 低频但有 Shizuku 术语与 channel 名称问题 |
| 第 8 批 | 数据层文案：`Quotes`（另建英文格言，不直译）、`UpdateChecker`、`Countdowns`、`ScheduledLock`、`WebDav`、`AutoBackup`、`Backup`、`StorageStats` | ~96 | 大部分是给 UI 提供 label / 错误消息，需要改成 `Context` 或 `@StringRes` 注入 |

每批完成后的统一动作：
1. 在 `docs/i18n/mapping.md` 追加该批表格（模块 / 中文原文 / key / 英文）；
2. `grep -rnP '"[^"]*[\x{4e00}-\x{9fff}]' <该批目录>` 应清零（注释除外）；
3. 检查 key 唯一、无同义重复、无 `"..." + x` 拼接；
4. 本机不能编译：至少用脚本校验 XML 良构与占位符编号（见第 3 节第 12 条）。

## 3. 替换代码时的坑（按踩坑概率排序）

1. **`stringResource()` 只能在 `@Composable` 里调用。** 本批已经出现的位置：
   - `BackupScreen` 的 4 个 `rememberLauncherForActivityResult` 回调、`persistDav()`、`NumberRow` 的 `onChange`；
   - `MeScreen` 的 6 个 launcher 回调、`OverlayDialog` 内按钮的 `onClick`。
   写法：Composable 顶部取 `val ctx = LocalContext.current`，回调里用 `ctx.getString(R.string.x, arg)`；或者把文案作为参数传进非 Composable 函数。**不要**在回调里直接 `stringResource`（编译不过）。
2. **拼字符串要改成参数化模板。** 典型：`"已删除 ${f.name}"` → `backup_local_deleted` + `%1$s`；`"$value$suffix"` + `NumberRow(label, suffix)` 这种"数字 + 单位"结构，英文不能沿用（`1 天` → `1 days`），要改成整句模板 `backup_auto_interval_days = "Back up every %1$d days"`，**需要给 `NumberRow` 加一个模板参数或换签名**；`"${f.size / 1024} KB · " + SimpleDateFormat(...)` 建议一次性给两参数（`%1$d` + `%2$s`）。
3. **所有按钮/回调里出现的 `%` 与 `$`：** Kotlin 模板 `${...}` 删掉后再进 XML；XML 里 `%1$s` 原样写，但注意 `&` → `&amp;`、`<`/`>` → `&lt;`/`&gt;`（`backup_title`、`backup_dav_hint` 已按此处理）。
4. **复数。** 中文没有复数，本批先用 `%1$d days`，值 = 1 时会显示 "1 days"。后续建议改成 `<plurals>` + `pluralStringResource`：`backup_auto_interval_days`、`backup_local_keep_count`、`backup_local_files_title`、`me_stat_days`、`backup_dav_restored`、`backup_import_restored`、`me_restore_done`、`me_export_zip_done`。
5. **`contentDescription` 也是文案**（无障碍朗读 + androidTest 定位）：`common_back / common_delete / common_decrease / common_increase` 已在第 1 批覆盖；装饰性图标保持 `contentDescription = null`，不要顺手加。
6. **prefs / 数据库里的字符串绝对不能翻译。** 例如 `TabPrefs` 存的是 `destination.name`（枚举名）、`hidden_tabs`；`AppSets` 存 JSON；`WebDav` 存 url/user/password/fileName（默认值 `yike-backup.zip` 是文件名）；白名单存包名。替换前先 `grep` 该字面量是否出现在 `putString/putStringSet/JSON/name/tag` 里——翻错了会让老用户数据"变孤儿"。
7. **`Route` / 逻辑比较不要依赖文案。** 现在有按标题匹配的迹象（如自定义倒数日/清单名），翻译后如果某处 `title == "..."` 就会静默失效。
8. **数据层返回的 label 要改成资源 id。** `data/StorageStats.kt` 的 `Item("安装包（APK）", ...)` 直接显示在 My → 存储空间弹窗里；建议改 `Item(@StringRes labelRes, bytes)` 由 UI 层 `stringResource`，避免数据层混入本地化字符串（`MeScreen` 现在直接 `Text(item.label)`）。
9. **Service / Receiver / 通知 / 无障碍描述是另一条路径**：只能 `context.getString(...)`；`NotificationChannel` 的名字只在创建时生效，改语言后老 channel 仍是旧语言 → 需要重建 channel（换 id 或升版本）；`service/LockAccessibilityService` 的 `android:description` 写在 `res/xml/*.xml`，要 `android:description="@string/lock_accessibility_desc"`（该 key 现在还是中文，见第 0 节）。
10. **术语必须固定**，否则同一功能在 5 个界面 5 种说法：

| 中文 | 英文 | 备注 |
|---|---|---|
| 一刻 | Yike / 一刻 | 产品名不译；`app_name` 为 `translatable="false"`，英文环境仍显示「一刻」——是否改显示 Yike 需产品决策 |
| 待办 | todos | 单条 = todo；列表 = list（清单） |
| 专注 | focus | 累计专注 total focus、专注记录 focus history / session |
| 锁机 | app lock | 「立即锁机」lock now |
| 硬核模式 | hardcore mode | 与 `严格模式 strict mode` 是两件事，别混 |
| 应用集 | app sets | |
| 应用列表（权限） | usage access | |
| 悬浮窗 | overlay | |
| 白名单 | whitelist | |
| 倒数日 | countdown days | |
| 四象限 | quadrant | |
| 记录（一次专注） | session | |

11. **标点与引号**：中文 `「」、，。；` 一律换 ASCII；`「我的 → 权限」` 这类半 UI 路径按实际界面名翻译（本批翻成 `Me → Permissions`，与 `me_row_permissions` 保持一致）。英文别用全角，也不要在资源末尾加空格/句号不统一。
12. **文案变长会挤爆布局**：英文普遍比中文长 30–50%。重点看 `fontSize 11–13sp` 的 summary（`SetupCard`、`ArrowPreference`、`SectionTitle`）、向导页底部两个按钮并排、`BackupScreen` 的「测试连接 / 立即上传」并排、`MeScreen` 两列统计卡。必要时用 `maxLines` + 缩短译文，**不要**手动加 `\n` 硬换行。
13. **校验手段**：本机没有 JDK/SDK，不能 `gradle` / `aapt`。用 `python3 -c "import xml.etree.ElementTree as ET; ET.parse(...)"` 校验良构；再写个小脚本比对 `values/` 与 `values-en/` 的 key 集合和占位符编号（同一 key 的 `%n$` 集合必须一致，否则运行期 `MissingFormatArgumentException`）。建议后续加 `tools/check_i18n.py` 进 CI。
14. **别一次全量替换**：一批一提交、每批留 `mapping.md` 记录。中文注释保留，`// 本地` / `// WebDAV` 这类不译。
15. **`data/Quotes.kt` 的格言不要直译**：那是中文格言库（含古文），英文版应另写一套英文 quotes（或按 locale 选库），且长句要检查卡片高度与 `ShareCardDialog` 出图。

---

## 第 2 批（已完成）：设置 / 功能增强 / 显示设置 / 权限 / 锁机首页

已处理 5 个文件，新增 87 条资源（`common_cancel/save`、`settings_update_*`、`settings_replay_*`、`boost_*`、`app_sets_*`、`tabsettings_*`、`permission_page_*`、`lock_home_*`），代码侧 121 处引用、5 个文件里中文字面量已清零。对照表见 `mapping.md` 的「第 2 批」。

本批顺带做的结构调整（都在这 5 个文件内）：
1. `LockScreen` 的 `private val WEEK = listOf("一"…"日")` 改成资源 id 数组（`lock_home_week_*`），在 `PeriodEditorDialog` 里 `stringResource(labelRes)`。中文单字 / 英文两位缩写是两种写法，只能走资源。
2. `TabSettingsScreen` 的 `stringResource(label) + if (Me) "（固定）"` 这种拼接改成 `tabsettings_fixed_label = "%1$s（固定）"` 模板。
3. `SettingsMiuix` 里模板遗留的 `settings_theme*` / `settings_check_update` / `send_log` / `about` 全部原样保留，只把写死的中文换成新 key；「检查更新」图标的 `contentDescription` 直接复用了已有的 `settings_check_update`。

## 第 3 批及以后（顺序按「用户最先看到」微调）

| 批次 | 范围 | 约处数 | 说明 |
|---|---|---|---|
| 第 3 批 | 待办域：`todo/AddTodoDialog.kt`、`todo/TodoScreen.kt`、`todo/TodoCard.kt`、`todo/TaskDetailDialog.kt`、`todo/QuadrantView.kt`、`component/TodoTxtImportDialog.kt` | ~143 | 首页 tab 最先看到；`AddTodoDialog` 是单文件最大点（72 处），建议单独一次提交 |
| 第 4 批 | 专注域：`FocusScreen`、`FocusDialogs`、`FinishScreen`、`BreatheScreen`、`MusicScreen`、`FocusSettingsScreen` | ~133 | `BoostScreen` 已在本批做完，`硬核模式/严格模式` 术语已定（hardcore mode / strict mode），这里要沿用 |
| 第 5 批 | 锁机其余页：`LockActiveScreen`、`LockFinishActivity`、`LockSettingsScreen`、`GuardActivity`、`Whitelist*`、`LockOverlayService`、`GuardService` | ~70 | 与第 2 批的 `lock_home_*` 术语一致；Service 里只能 `context.getString` |
| 第 6 批 | 统计 / 清单 / 倒数日 / 历史：`StatsScreen`、`TodoSetScreen`、`CountdownScreen`、`HistoryScreen`、`CountdownRow`、`ShareCardDialog` | ~207 | 中频页，量最大 |
| 第 7 批 | 应用集 + 裁剪 + 后台通知：`AppSets*`、`CropImageActivity`、`ReminderService`、`FloatingBubbleService`、`receiver/*` | ~105 | 直接复用第 2 批的 `app_sets_title` / `app_sets_summary` |
| 第 8 批 | 数据层文案：`UpdateChecker`（含设置页那个 Toast）、`ScheduledLock.daysLabel()`、`StorageStats`、`Countdowns`、`WebDav`、`AutoBackup`、`Backup`、`Quotes`（另建英文格言） | ~96 | 需要给数据层拿 Context 或改用 `@StringRes`，改动面比 UI 大 |

## 第 2 批新踩到的坑（补充到第 3 节清单）

16. **模板遗留的 key 词干会撞**：`settings_page_scale(_summary)` 已经占用了 `settings_page_`，所以这批的设置页改用 `settings_update_*` / `settings_replay_*`。加新 key 前先 `grep 'name="前缀' values/strings.xml` 确认词干没被占。
17. **枚举 / 顶层常量里的文案**：`LockScreen` 的 `WEEK` 是文件级 `private val`，不能调 `stringResource`。做法是存资源 id 数组、渲染时再 `stringResource(id)`；同理适用于以后 `Repeat` / `Countdown` 的规则标签。
18. **data 层的 label 是本批最大的缺口**：`LockPeriod.daysLabel()`（工作日/周末/每天）、`UpdateChecker` 的 Toast 消息、`StorageStats.Item.label` 都在数据层拼中文。三种处理方式，按代价从小到大：给函数加 `Context` 参数用 `getString`；改成返回 `@StringRes Int`；把 label 组装下沉到 UI 层。第 8 批统一处理，先别在 UI 文件里硬塞。
19. **`values-en` 必须和 `values` 同步补齐**：`widget_description` 只有中文默认，`values-en` 缺这条，英文界面小组件会显示中文。以后每加一条都要两边同时加（本批已用脚本校验 87 条两边一致、占位符逐条相同）。
20. **一行里的「文案 + 分支后缀」要变模板**：`"${daysLabel()}${if (enabled) "" else " · 已关闭"}"` → `if (enabled) daysLabel() else stringResource(lock_home_period_disabled, daysLabel())`。别保留字符串相加。
21. **Toast 的消息来源要追一层**：`SettingsMiuix` 里 `UpdateChecker.check { msg -> Toast.makeText(context, msg, …) }`，Toast 本身没中文，但 `msg` 是数据层中文——只换 UI 文件会漏。
