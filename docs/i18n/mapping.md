# 英文本地化对照表 — 第 1 批

覆盖文件（5 个，全部 `app/src/main/java/com/yike/focus/ui/screen/`）：

| # | 文件 | 界面 |
|---|------|------|
| 1 | `setup/SetupWizardScreen.kt` | 首次启动引导向导 |
| 2 | `setup/DisclaimerScreen.kt` | 首次安装免责声明 |
| 3 | `backup/BackupScreen.kt` | 备份与恢复 |
| 4 | `licenses/LicensesScreen.kt` | 开源许可证 |
| 5 | `me/MeScreen.kt` | 我的 / 设置 |

产出：`app/src/main/res/values-en/strings.xml`，新增 **136** 条英文资源（`values/strings.xml` 未改动，未与之重名）。

命名规则：`<模块>_<组件>_<角色>`；`common_*` 为多个界面共用的短词。占位符统一 `%1$s` / `%1$d`，代码里不再拼接。
术语：一刻 = Yike、待办 = todos、专注 = focus、锁机 = app lock、应用列表 = usage access、悬浮窗 = overlay、硬核模式 = hardcore mode、应用集 = app sets、清单 = list、记录 = session。

---

## 1. 通用（多个界面共用）

| 模块 | 中文原文 | 资源 key | 英文 |
|---|---|---|---|
| common | 返回 | `common_back` | Back |
| common | 删除 | `common_delete` | Delete |
| common | 减少 | `common_decrease` | Decrease |
| common | 增加 | `common_increase` | Increase |
| common | 好 | `common_ok` | OK |
| common | 知道了 | `common_got_it` | Got it |
| common | 提示 | `common_notice` | Notice |

## 2. 引导向导 `setup_wizard_*`

| 模块 | 中文原文 | 资源 key | 英文 |
|---|---|---|---|
| 引导向导 | 跳过 | `setup_wizard_skip` | Skip |
| 引导向导 | 番茄钟 + 待办 + 锁机，数据只存在这台手机里。\n开始使用前，先花一分钟把这些设置过一下。 | `setup_wizard_welcome_body` | Pomodoro, todos and app lock — all data stays on this phone.\nBefore you start, take a minute to go through these settings. |
| 引导向导 | 通知 | `setup_wizard_step_notification_title` | Notifications |
| 引导向导 | 专注结束、每日提醒都靠它。关掉就收不到提醒了。 | `setup_wizard_step_notification_summary` | Focus endings and daily reminders depend on them. Turn them off and you will miss both. |
| 引导向导 | 允许一刻发送通知 | `setup_wizard_permission_notification_summary` | Allow Yike to send notifications |
| 引导向导 | 必要权限 | `setup_wizard_step_permissions_title` | Required permissions |
| 引导向导 | 这几项是锁机和拦截真正生效的前提，都能之后在「我的 → 权限」里补。 | `setup_wizard_step_permissions_summary` | These are what make app lock and blocking work. You can also grant them later in Me → Permissions. |
| 引导向导 | 无障碍 | `setup_wizard_permission_accessibility_title` | Accessibility |
| 引导向导 | 锁机时拦住返回和主页键 | `setup_wizard_permission_accessibility_summary` | Catches Back and Home while the phone is locked |
| 引导向导 | 应用列表 | `setup_wizard_permission_usage_title` | Usage access |
| 引导向导 | 判断你在用哪个应用（硬核模式） | `setup_wizard_permission_usage_summary` | Tells which app you are in (hardcore mode) |
| 引导向导 | 拦截页需要盖在其他应用之上 | `setup_wizard_permission_overlay_summary` | The block screen has to sit on top of other apps |
| 引导向导 | 勿扰访问 | `setup_wizard_permission_dnd_title` | Do Not Disturb access |
| 引导向导 | 计时时自动开勿扰（可选） | `setup_wizard_permission_dnd_summary` | Turns Do Not Disturb on while timing (optional) |
| 引导向导 | 所有文件访问 | `setup_wizard_permission_all_files_title` | All files access |
| 引导向导 | 选音乐目录、备份到本地（可选） | `setup_wizard_permission_all_files_summary` | Pick a music folder and back up locally (optional) |
| 引导向导 | Shizuku（可选） | `setup_wizard_permission_shizuku_title` | Shizuku (optional) |
| 引导向导 | 想让专注时自动暂停分心应用，才需要它。不装也能正常计时。 | `setup_wizard_permission_shizuku_summary` | Only needed to pause distracting apps during focus. Timers work fine without it. |
| 引导向导 | 已授权，可在「应用集」里设置要暂停的应用 | `setup_wizard_shizuku_state_ready` | Granted — choose the apps to pause in App sets |
| 引导向导 | 已安装，点一下申请授权 | `setup_wizard_shizuku_state_no_permission` | Installed — tap to grant access |
| 引导向导 | 未安装或未启动（可选，跳过也没关系） | `setup_wizard_shizuku_state_missing` | Not installed or not running (optional, safe to skip) |
| 引导向导 | 未安装 Shizuku：装好并启动后再回来授权即可 | `setup_wizard_shizuku_not_installed` | Shizuku is not installed. Install it, start it, then come back to grant access. |
| 引导向导 | 省电与自启动 | `setup_wizard_step_power_title` | Battery and autostart |
| 引导向导 | 未豁免时深度休眠会延迟提醒，建议设为「无限制」。 | `setup_wizard_step_power_summary` | Deep sleep delays reminders unless Yike is exempt. Set it to Unrestricted. |
| 引导向导 | 省电策略 | `setup_wizard_battery_title` | Battery optimization |
| 引导向导 | 允许后台常驻，提醒才准 | `setup_wizard_battery_summary` | Keeps running in the background so reminders stay on time |
| 引导向导 | 自启动权限 | `setup_wizard_autostart_title` | Autostart |
| 引导向导 | 系统不提供查询接口，请去系统设置里确认允许 | `setup_wizard_autostart_summary` | Android gives no way to read this back — confirm it in system settings |
| 引导向导 | 一切就绪 | `setup_wizard_ready_title` | All set |
| 引导向导 | 确认下面各项状态，之后都能在设置里调整。 | `setup_wizard_ready_summary` | Check the status below. Everything here can be changed in Settings later. |
| 引导向导 | 已开启 | `setup_wizard_status_on` | On |
| 引导向导 | 未开启 | `setup_wizard_status_off` | Off |
| 引导向导 | 已完成 | `setup_wizard_check_done` | Done |
| 引导向导 | 未完成 | `setup_wizard_check_pending` | Not done |
| 引导向导 | 去开启 | `setup_wizard_action_enable` | Turn on |
| 引导向导 | 去设置 / 前往设置 | `setup_wizard_action_settings` | Open settings |
| 引导向导 | 申请授权 | `setup_wizard_action_grant` | Request access |
| 引导向导 | 上一步 | `setup_wizard_prev` | Previous |
| 引导向导 | 下一步 | `setup_wizard_next` | Next |
| 引导向导 | 开始使用 | `setup_wizard_start` | Start |
| 引导向导 | 开始使用（可稍后补） | `setup_wizard_start_anyway` | Start anyway |

## 3. 免责声明 `disclaimer_*`

| 模块 | 中文原文 | 资源 key | 英文 |
|---|---|---|---|
| 免责声明 | 使用前请阅读 | `disclaimer_title` | Before you begin |
| 免责声明 | 「一刻」是一款独立开发的效率工具。功能设计参考了经典的番茄工作法，以及行业内同类应用的通用交互逻辑。 | `disclaimer_about` | Yike is an independently built productivity tool. Its features follow the classic Pomodoro technique and the interaction patterns common to similar apps. |
| 免责声明 | 本项目的代码（除明确标注的第三方开源库外）、界面与图标均由 AI 辅助完成。 | `disclaimer_ai_generated` | The code (except clearly marked third-party open source libraries), the interface and the icons were produced with AI assistance. |
| 免责声明 | 如你觉得本项目的设计有何不妥，请通过 Issue 联系开发者。 | `disclaimer_contact` | If anything about this design bothers you, reach the developer through an Issue. |
| 免责声明 | 不同意 | `disclaimer_reject` | Decline |
| 免责声明 | 同意并继续 | `disclaimer_accept` | Agree and continue |

## 4. 备份与恢复 `backup_*`

| 模块 | 中文原文 | 资源 key | 英文 |
|---|---|---|---|
| 备份与恢复 | 备份与恢复 | `backup_title` | Backup & Restore |
| 备份与恢复 | 本地备份 | `backup_local_section_title` | Local backup |
| 备份与恢复 | 保存到「下载/${AutoBackup.FOLDER}」，卸载 App 也不会丢 | `backup_local_section_summary` | Saved to Download/%1$s — survives uninstalling the app |
| 备份与恢复 | 自动备份 | `backup_auto_backup_label` | Auto backup |
| 备份与恢复 | 每几天备份一次（+ 后缀「天」） | `backup_auto_interval_days` | Back up every %1$d days |
| 备份与恢复 | 保留份数（+ 后缀「份」） | `backup_local_keep_count` | Keep %1$d backups |
| 备份与恢复 | 立即备份 | `backup_local_backup_now` | Back up now |
| 备份与恢复 | 备份中… | `backup_local_backing_up` | Backing up… |
| 备份与恢复 | 已备份 $it | `backup_local_done` | Backed up to %1$s |
| 备份与恢复 | 备份失败：${it.message} | `backup_local_failed` | Backup failed: %1$s |
| 备份与恢复 | 上次自动备份： | `backup_local_last_time` | Last auto backup: %1$s |
| 备份与恢复 | 本地备份文件（${files.size}） | `backup_local_files_title` | Local backups (%1$d) |
| 备份与恢复 | 已删除 ${f.name} | `backup_local_deleted` | Deleted %1$s |
| 备份与恢复 | 还没有本地备份 | `backup_local_empty` | No local backups yet |
| 备份与恢复 | WebDAV 备份 | `backup_dav_section_title` | WebDAV backup |
| 备份与恢复 | 存到你自己的网盘（坚果云、Nextcloud 等） | `backup_dav_section_summary` | Store it on your own cloud drive (Nutstore, Nextcloud, etc.) |
| 备份与恢复 | 服务器地址（含目录） | `backup_dav_url_label` | Server address (incl. folder) |
| 备份与恢复 | 用户名 | `backup_dav_user_label` | Username |
| 备份与恢复 | 密码 / 应用密码 | `backup_dav_password_label` | Password / app password |
| 备份与恢复 | 备份文件名 | `backup_dav_filename_label` | Backup file name |
| 备份与恢复 | 测试连接 | `backup_dav_test` | Test connection |
| 备份与恢复 | 立即上传 | `backup_dav_upload` | Upload now |
| 备份与恢复 | 从服务器恢复 | `backup_dav_restore` | Restore from server |
| 备份与恢复 | 连接失败 | `backup_dav_test_failed` | Connection failed |
| 备份与恢复 | 上传失败 | `backup_dav_upload_failed` | Upload failed |
| 备份与恢复 | 恢复失败（WebDAV 兜底提示） | `backup_dav_restore_failed` | Restore failed |
| 备份与恢复 | 已恢复：待办 ${res.todos} 条、记录 ${res.sessions} 条、清单 ${res.sets} 个 | `backup_dav_restored` | Restored %1$d todos, %2$d sessions and %3$d lists |
| 备份与恢复 | 坚果云：…\nNextcloud：…（WebDAV 地址示例） | `backup_dav_hint` | Nutstore: https://dav.jianguoyun.com/dav/&lt;folder&gt;, use an app password.\nNextcloud: https://&lt;domain&gt;/remote.php/dav/files/&lt;username&gt;/&lt;folder&gt;. |
| 备份与恢复 | 手动导入导出 | `backup_manual_section_title` | Manual import and export |
| 备份与恢复 | 想自己存到别处时用 | `backup_manual_section_summary` | For keeping a copy somewhere else |
| 备份与恢复 | 从文件恢复 | `backup_manual_restore_title` | Restore from file |
| 备份与恢复 | 选择 zip 或旧版 JSON 备份 | `backup_manual_restore_summary` | Pick a zip or an older JSON backup |
| 备份与恢复 | 导出 CSV | `backup_manual_csv_title` | Export CSV |
| 备份与恢复 | 专注记录导出成表格 | `backup_manual_csv_summary` | Export focus sessions as a spreadsheet |
| 备份与恢复 | 导出 todo.txt | `backup_manual_todotxt_export_title` | Export todo.txt |
| 备份与恢复 | 把所有待办导出成 todo.txt | `backup_manual_todotxt_export_summary` | Export every todo into todo.txt |
| 备份与恢复 | 导入 todo.txt | `backup_manual_todotxt_import_title` | Import todo.txt |
| 备份与恢复 | 从 todo.txt 批量导入，可预览勾选 | `backup_manual_todotxt_import_summary` | Batch import from todo.txt, preview and pick first |
| 备份与恢复 | 执行 | `backup_manual_run` | Run |
| 备份与恢复 | 无法读取文件（MeScreen 里为「读不到文件」） | `backup_import_read_failed` | Unable to read the file |
| 备份与恢复 | 没解析到任务，检查一下文件格式 | `backup_import_nothing_parsed` | No tasks found. Check the file format. |
| 备份与恢复 | 已导入 $n 条待办。时长、轮数、象限等具体设置请自行查看并调整。 | `backup_import_done` | Imported %1$d todos. Please review the durations, rounds and quadrants yourself. |
| 备份与恢复 | 已恢复：待办 ${res.todos} 条、记录 ${res.sessions} 条 | `backup_import_restored` | Restored %1$d todos and %2$d sessions |
| 备份与恢复 | 恢复失败：${it.message} | `backup_restore_failed` | Restore failed: %1$s |
| 备份与恢复 | 已导出 CSV | `backup_export_csv_done` | CSV exported |
| 备份与恢复 | 已导出 todo.txt | `backup_export_todotxt_done` | todo.txt exported |
| 备份与恢复 | 导出失败：${it.message} | `backup_export_failed` | Export failed: %1$s |

## 5. 开源许可证 `licenses_*`

| 模块 | 中文原文 | 资源 key | 英文 |
|---|---|---|---|
| 许可证 | 开源许可证 | `licenses_title` | Open source licenses |
| 许可证 | 参考与致谢 | `licenses_section_credits` | Credits |
| 许可证 | 数据来源 | `licenses_section_data` | Data sources |
| 许可证 | 引导流程与界面思路参考 | `licenses_credit_frosthush` | Onboarding flow and interface inspiration |
| 许可证 | 界面与计时交互参考 | `licenses_credit_tomato` | Interface and timer interaction reference |
| 许可证 | 每日格言数据来自公开接口 v1.hitokoto.cn | `licenses_hitokoto_source` | Daily quotes come from the public v1.hitokoto.cn API |

## 6. 我的 / 设置 `me_*`

| 模块 | 中文原文 | 资源 key | 英文 |
|---|---|---|---|
| 我的 | 设置（页面标题） | `me_page_title` | Settings |
| 我的 | 累计专注 | `me_stat_total_focus` | Total focus |
| 我的 | ${totalSeconds / 3600} 小时 | `me_stat_hours` | %1$d h |
| 我的 | 专注天数 | `me_stat_focus_days` | Focus days |
| 我的 | $totalDays 天 | `me_stat_days` | %1$d days |
| 我的 | 专注设置 | `me_row_focus_settings` | Focus settings |
| 我的 | 自动休息、休息后自动继续 | `me_row_focus_settings_summary` | Auto breaks, resume after a break |
| 我的 | 锁机设置 | `me_row_lock_settings` | App lock settings |
| 我的 | 白名单入口、锁机背景与音乐 | `me_row_lock_settings_summary` | Whitelist entry, lock background and music |
| 我的 | 专注记录 | `me_row_history` | Focus history |
| 我的 | 每一次专注都会存档 | `me_row_history_summary` | Every focus session is saved |
| 我的 | 本地自动备份、WebDAV、手动导入导出 | `me_row_backup_summary` | Local auto backup, WebDAV, manual import and export |
| 我的 | 存储空间（行标题 + 弹窗标题复用） | `me_row_storage` | Storage |
| 我的 | 共占用 ${format(total)} | `me_row_storage_summary` | Using %1$s |
| 我的 | 显示设置 | `me_row_display` | Display |
| 我的 | 底栏页、习惯与倒数日的显示方式 | `me_row_display_summary` | Bottom bar pages, habits and countdown days |
| 我的 | 设置（前往设置页的入口） | `me_row_settings` | Settings |
| 我的 | 界面、主题、更新检查 | `me_row_settings_summary` | Interface, theme, update checks |
| 我的 | 权限 | `me_row_permissions` | Permissions |
| 我的 | 通知、悬浮窗、电池优化 | `me_row_permissions_summary` | Notifications, overlay, battery optimization |
| 我的 | 关于 | `me_row_about` | About |
| 我的 | 版本信息与开源许可 | `me_row_about_summary` | Version info and open source licenses |
| 我的 | 这里能算到的共 ${format(sum)}；系统设置里的数字还包含 ART 编译产物与系统缓存 | `me_storage_dialog_summary` | Counted here: %1$s. The number in system settings also includes ART compiled code and system cache. |
| 我的 | 清理无用图片 | `me_storage_clean_images` | Clean unused images |
| 我的 | 清理缓存 | `me_storage_clean_cache` | Clear cache |
| 我的 | 已清理无用图片 ${format(freed)} | `me_storage_images_freed` | Freed %1$s of unused images |
| 我的 | 已清理 ${format(freed)} | `me_storage_cache_freed` | Freed %1$s |
| 我的 | 已导出压缩包，包含 $it 张卡片背景 | `me_export_zip_done` | Exported archive with %1$d card backgrounds |
| 我的 | 恢复完成：待办集 ${r.sets}，待办 ${r.todos}，记录 ${r.sessions}，图片 ${r.images} | `me_restore_done` | Restore complete: %1$d lists, %2$d todos, %3$d sessions, %4$d images |

---

## 7. 复用已有 key（不新增，`values/strings.xml` 里已存在且英文可用）

| 模块 | 中文原文 | 资源 key | 英文（现有） |
|---|---|---|---|
| 引导向导 / 我的 | 通知权限 | `permission_notification` | Notifications |
| 引导向导 | 悬浮窗 | `permission_overlay` | Overlay |
| 引导向导（2 处标题） | 一刻（应用名） | `app_name`（`translatable="false"`） | 一刻（保持产品名，英文环境也显示「一刻」） |

> `app_name` 是 `translatable="false"`，所以英文环境 App 名仍是「一刻」。若英文版希望显示 Yike，需要单独加一个可翻译的 key（如 `app_name_en`）——这是产品决策，不在本批次处理。

## 8. 同一 key 的多处复用（替换时全都要换）

| 资源 key | 使用位置 |
|---|---|
| `backup_title` | `BackupScreen` 标题；`MeScreen` 的「备份与恢复」行 |
| `backup_auto_backup_label` | `BackupScreen` 本地区块 + WebDAV 区块 |
| `backup_auto_interval_days` | `BackupScreen` `localDays` 与 `davDays` 两处 `NumberRow` |
| `me_row_storage` | `MeScreen` 存储行标题 + 存储弹窗标题 |
| `setup_wizard_permission_usage_title` | 引导向导「应用列表」卡片标题 + 就绪清单行 |
| `setup_wizard_battery_title` | 「省电策略」卡片标题 + 就绪清单行 |
| `setup_wizard_permission_shizuku_title` | Shizuku 步骤标题 + 就绪清单行 |
| `backup_import_nothing_parsed` / `backup_import_done` / `backup_export_csv_done` / `backup_export_todotxt_done` / `backup_export_failed` / `backup_restore_failed` / `backup_import_read_failed` | `BackupScreen` 与 `MeScreen` 各有一份（Me 页的导出/导入路径） |
| `common_back` | `BackupScreen`、`LicensesScreen` 的返回按钮 `contentDescription` |

## 9. 明确不翻译（保持原样）

- 产品名与第三方名：一刻 / 一刻 (Yike)、霜息 (FrostHush)、一言 Hitokoto、Jetpack Compose、Kotlin、Miuix、OkHttp、Shizuku、Nextcloud、坚果云 → Nutstore（仅文案内提及，库列表里的名字不改）
- 许可证名：Apache License 2.0、GNU GPL v3
- URL、文件名：`yike-backup.zip`、`yike-sessions.csv`、`yike-todo.txt`、`todo.txt`、`CSV`
- 技术量词与格式：`KB`、`MM-dd HH:mm`、`Download/`（目录名走 `AutoBackup.FOLDER` 常量）

---

# 英文本地化对照表 — 第 2 批

覆盖文件（5 个，均在 `app/src/main/java/com/yike/focus/ui/screen/`）：

| # | 文件 | 界面 |
|---|------|------|
| 1 | `settings/SettingsMiuix.kt` | 设置页 |
| 2 | `boost/BoostScreen.kt` | 功能增强 |
| 3 | `tabsettings/TabSettingsScreen.kt` | 显示设置 |
| 4 | `permission/PermissionScreen.kt` | 权限 |
| 5 | `lock/LockScreen.kt` | 锁机首页 |

新增 **87** 条（`values/strings.xml` 中文默认 + `values-en/strings.xml` 英文，key 与占位符逐条对应）。代码侧共 121 处资源引用，其中 90 处指向本批新 key、31 处复用已有 key。

命名说明：设置页用 `settings_update_*` / `settings_replay_*`，**没有**用 `settings_page_*`——模板遗留的 `settings_page_scale(_summary)` 已经占了那个词干；`settings_theme*` / `settings_monet` 等老 key 全部保持原样未动。

下表「中文原文」列即 `values/strings.xml` 的默认值（与代码里原来的字面量一致），替换代码时以此为准。

### 2.1 通用
| 资源 key | 中文原文 | 英文 |
|---|---|---|
| common_cancel | 取消 | Cancel |
| common_save | 保存 | Save |

### 设置页 · 更新与引导
| 资源 key | 中文原文 | 英文 |
|---|---|---|
| settings_update_auto_check | 自动检查更新 | Check for updates automatically |
| settings_update_auto_check_summary | 打开 App 时检查 GitHub Releases 是否有新版本 | Checks GitHub Releases for a new version when the app opens |
| settings_update_check_now | 立即检查更新 | Check now |
| settings_update_current_version | 当前版本 %1$s | Version %1$s |
| settings_update_accel_title | 使用 GitHub 加速下载 | Use GitHub mirrors |
| settings_update_accel_summary | 下载新版本时走国内镜像 | Download updates through a mirror |
| settings_replay_setup | 重新查看引导 | Replay setup |
| settings_replay_setup_summary | 再走一遍首次设置向导 | Walk through the first-run wizard again |

### 功能增强 · 开关
| 资源 key | 中文原文 | 英文 |
|---|---|---|
| boost_title | 功能增强 | Enhancements |
| boost_hardcore_title | 硬核模式 | Hardcore mode |
| boost_hardcore_summary | 计时期间跳到白名单以外的应用，就弹拦截页把你拉回来 | Opening any app outside the whitelist while timing brings the block screen back |
| boost_strict_title | 严格模式 | Strict mode |
| boost_strict_summary | 计时中不能暂停、不能提前结束，返回手势也退不出去 | No pausing, no finishing early, and the back gesture cannot leave the timer |
| boost_block_desktop_title | 禁止桌面和多任务 | Block Home and Recents |
| boost_block_desktop_summary | 专注时切到桌面或最近任务会被拉回计时页（不需要无障碍） | Switching to Home or Recents during focus pulls you back to the timer (no accessibility needed) |
| boost_block_desktop_needs_permission | 需要「应用列表」和「显示在其他应用上层」两个权限，去「我的 → 权限」开启 | Needs Usage access and Overlay. Turn them on in Me → Permissions. |
| boost_hide_recents_title | 在最近任务里隐藏 | Hide from Recents |
| boost_hide_recents_summary | 专注时本应用不出现在多任务列表里 | The app stays out of the Recents list while you focus |
| boost_dnd_title | 勿扰模式 | Do Not Disturb |
| boost_dnd_summary | 计时开始时自动开启勿扰，结束恢复原状 | Turns Do Not Disturb on when timing starts and restores it afterwards |
| boost_dnd_needs_permission | 需要「勿扰访问」权限，去「我的 → 权限」开启 | Needs Do Not Disturb access. Turn it on in Me → Permissions. |

### 功能增强 · 应用集入口
| 资源 key | 中文原文 | 英文 |
|---|---|---|
| app_sets_title | 应用集 | App sets |
| app_sets_summary | 管理专注白名单与专注屏蔽的应用集合 | Manage the sets of apps allowed or blocked during focus |

### 显示设置
| 资源 key | 中文原文 | 英文 |
|---|---|---|
| tabsettings_section_bottom_bar | 底栏 | Bottom bar |
| tabsettings_fixed_label | %1$s（固定） | %1$s (fixed) |
| tabsettings_keep_two | 至少保留两页 | Keep at least two pages |
| tabsettings_saved_restart | 已保存，重启 App 后生效 | Saved. Restart the app to apply. |
| tabsettings_section_startup | 启动 | Startup |
| tabsettings_start_page | 开屏进入 | Open on start |
| tabsettings_start_page_dialog | 开屏进入哪一页 | Open which page on start |
| tabsettings_start_set_restart | 已设置，重启 App 后生效 | Set. Restart the app to apply. |
| tabsettings_section_display | 显示 | Visibility |
| tabsettings_hide_habits_title | 隐藏今天不用做的习惯 | Hide habits not due today |
| tabsettings_hide_habits_summary | 关掉后这些待办会置灰排在列表最后 | When off, those todos are greyed out at the end of the list |
| tabsettings_hide_future_title | 隐藏未到显示日期的倒数日 | Hide countdowns that have not started |
| tabsettings_hide_future_summary | 关掉后这些倒数日会置灰置底，不会消失 | When off, they are greyed out at the bottom instead of disappearing |

### 权限页
| 资源 key | 中文原文 | 英文 |
|---|---|---|
| permission_page_title | 权限 | Permissions |
| permission_page_usage_summary | 读取「正在使用哪个 App」，硬核模式靠它判断要不要拦 | Reads which app is in front; hardcore mode uses it to decide what to block |
| permission_page_overlay_title | 显示在其他应用上层 | Display over other apps |
| permission_page_shizuku_summary | 专注时暂停分心应用需要它；不装也能正常计时 | Needed to pause distracting apps during focus; timers work without it |
| permission_page_shizuku_not_installed | 未安装 Shizuku：可先安装 Shizuku 再回来授权（可选） | Shizuku is not installed. Install it first, then come back to grant access (optional). |
| permission_page_notification_summary | 番茄结束、离开计时页的提醒 | Reminders when a pomodoro ends or you leave the timer |
| permission_page_accessibility_title | 无障碍（锁机用） | Accessibility (for app lock) |
| permission_page_accessibility_summary | 锁机时拦住返回/主页键，并把锁机页拉回前台 | Catches Back and Home during app lock and brings the lock screen back to the front |
| permission_page_dnd_summary | 计时开始自动开勿扰、结束自动关 | Turns Do Not Disturb on when timing starts and off when it ends |
| permission_page_all_files_summary | 选音乐目录、读取本地音频要用 | Needed to pick a music folder and read local audio |
| permission_page_keepalive_title | 后台保活设置 | Background keep-alive |
| permission_page_keepalive_summary | 关闭电池优化 + 允许自启动 / 锁定后台 | Turn off battery optimization, allow autostart and lock the app in Recents |
| permission_page_battery_title | 忽略电池优化 | Ignore battery optimization |
| permission_page_battery_summary | 后台计时和守护不被系统清理 | Keeps background timing and guarding from being killed |

### 锁机首页
| 资源 key | 中文原文 | 英文 |
|---|---|---|
| lock_home_title | 锁机 | App lock |
| lock_home_breathe_title | 小憩 | Take a breather |
| lock_home_breathe_subtitle | 90 秒呼吸练习，把注意力拉回身体 | A 90-second breathing exercise to bring your attention back to your body |
| lock_home_quick_lock_title | 立刻开始快速锁机 | Start a quick lock |
| lock_home_quick_lock_subtitle | 选择锁机时长，并立刻开始锁机 | Pick how long to lock, then start right away |
| lock_home_add_period_title | 添加自定义锁机时间段 | Add a scheduled lock period |
| lock_home_add_period_subtitle | 可以设置多个时段，比如 22:30-23:30、01:00-06:00 | Add as many as you need, for example 22:30-23:30 or 01:00-06:00 |
| lock_home_periods_title | 定时锁机时段 | Scheduled lock periods |
| lock_home_periods_empty | 还没有时段，点上面的卡片添加 | No periods yet. Tap a card above to add one. |
| lock_home_periods_count | 共 %1$d 个时段，到点自动进入锁机 | %1$d periods — locking starts automatically |
| lock_home_period_disabled | %1$s · 已关闭 | %1$s · off |
| lock_home_periods_warning | ⚠️ 到点会自动跳到锁机页，不完成后无法退出 | ⚠️ Locking starts automatically and cannot be exited until it ends |
| lock_home_no_accessibility | 没有无障碍权限，请授予一刻的无障碍权限 | Accessibility is off. Grant Yike accessibility access to use app lock. |
| lock_home_duration_title | 锁机时长 | Lock duration |
| lock_home_duration_summary | 锁机期间屏幕常亮，返回和上滑都不生效，到时间自动结束。 | The screen stays on, Back and swipe-up do nothing, and the lock ends on time. |
| lock_home_minutes | %1$d 分钟 | %1$d min |
| lock_home_custom_minutes | 自定义分钟 | Custom minutes |
| lock_home_start | 开始 | Start |
| lock_home_confirm_title | 即将开始锁机 | Starting app lock |
| lock_home_confirm_counting | 还有 %1$d 秒。倒计时结束后会锁机 %2$d 分钟，期间上滑回桌面也会被拉回来。 | Starting in %1$d s. Then the phone locks for %2$d min; swiping home pulls you back. |
| lock_home_confirm_ready | 锁机 %1$d 分钟，期间不能提前退出。 | Locks for %1$d min. You cannot exit early. |
| lock_home_confirm_wait | 请稍等 %1$d | Please wait %1$d |
| lock_home_confirm_start | 开始锁机 | Lock now |
| lock_home_editor_title | 设置定时锁机时段 | Edit lock period |
| lock_home_editor_start | 开始时间 | Start time |
| lock_home_editor_end | 结束时间 | End time |
| lock_home_editor_repeat | 重复 | Repeat |
| lock_home_editor_overnight_hint | 结束时间早于开始时间时，表示跨夜（比如 22:30 - 06:00） | An end time earlier than the start time means overnight (for example 22:30 - 06:00) |
| lock_home_week_mon | 一 | Mo |
| lock_home_week_tue | 二 | Tu |
| lock_home_week_wed | 三 | We |
| lock_home_week_thu | 四 | Th |
| lock_home_week_fri | 五 | Fr |
| lock_home_week_sat | 六 | Sa |
| lock_home_week_sun | 日 | Su |

## 2.7 复用已有 key（本批没有新增）

| 资源 key | 中文原文 | 用在哪里 |
|---|---|---|
| `common_back` | 返回 | `BoostScreen` / `TabSettingsScreen` / `PermissionScreen` 返回按钮的 `contentDescription` |
| `common_delete` | 删除 | `LockScreen` 时段编辑器「删除」按钮 |
| `permission_notification` | 通知 | `PermissionScreen` 通知行标题 |
| `setup_wizard_permission_usage_title` | 应用列表 | `PermissionScreen` 标题（英文 Usage access） |
| `setup_wizard_permission_dnd_title` | 勿扰访问 | `PermissionScreen` 标题 |
| `setup_wizard_permission_all_files_title` | 所有文件访问 | `PermissionScreen` 标题 |
| `setup_wizard_permission_shizuku_title` | Shizuku（可选） | `PermissionScreen` 标题 |
| `setup_wizard_permission_overlay_summary` | 拦截页要盖在其他应用之上 | `PermissionScreen` 悬浮窗行说明（比第 1 批原文少一个「需要」，语义相同） |
| `setup_wizard_action_enable` | 去开启 | `PermissionScreen` 7 个操作按钮 |
| `setup_wizard_action_grant` | 申请授权 | `PermissionScreen` Shizuku 行按钮 |
| `setup_wizard_action_settings` | 去设置 | `PermissionScreen` 后台保活 / 忽略电池优化两个按钮 |
| `setup_wizard_status_on` / `_off` | 已开启 / 未开启 | `PermissionRow` 行内状态文字 |
| `me_row_display` | 显示设置 | `TabSettingsScreen` 页面标题（与「我的 → 显示设置」同一文案） |
| `settings_check_update` | 检查更新 | `SettingsMiuix` 更新图标 `contentDescription`（模板遗留的英文 key） |

> 遗留整理建议（要动 `SetupWizardScreen`，本批没动）：`setup_wizard_action_enable` / `_grant` / `_settings` / `_status_on` / `_status_off` / `setup_wizard_permission_*_title` 实际上都是通用词，权限页已经在用了，后续可以统一改名成 `common_action_*` / `permission_*_title`。

## 2.8 这批判断了但没翻的地方（都在别的文件里，等你排批次）

| 位置 | 内容 | 原因 |
|---|---|---|
| `data/UpdateChecker.kt` | `UpdateChecker.check { msg -> Toast(...) }` 的 msg（15 条中文） | 设置页「立即检查更新」的 Toast 文案来自数据层，本批只换了按钮/标题；英文界面点检查更新，Toast 仍是中文 |
| `data/ScheduledLock.kt` | `LockPeriod.daysLabel()`：工作日 / 周末 / 每天 / 一…日 | data 层没有 Context；本批只翻了「· 已关闭」这半句（`lock_home_period_disabled`） |
| `data/StorageStats.kt` | 存储弹窗里的条目名 | 第 1 批已记录，仍未处理 |
| `LockScreen` 的 `p.startLabel()` / `endLabel()` | `%02d:%02d` 时间格式 | 不是文案，保留 |
| widget | `values/` 有 `widget_description`（中文），`values-en/` 里没有 | 英文界面小组件仍是中文，属你在改的 widget 范围 |

其他一律没碰：prefs key、`LockPeriod` 存储字段、`Route` 名、`yike-*.zip/csv/txt` 文件名、`⚠️` 之类的符号保持在资源里。
