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
