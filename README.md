<p align="center">
  <img src="https://raw.githubusercontent.com/AABCD233/Yike/main/app/src/main/res/drawable-nodpi/ic_about_a1.png" width="120" alt="一刻">
</p>

<h1 align="center">一刻</h1>

<p align="center">
  <a href="https://github.com/AABCD233/Yike/releases/latest">
    <img src="https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD-releases-4D6BFE?style=flat-square" alt="下载">
  </a>
  <img src="https://img.shields.io/badge/version-2.1.0-black?style=flat-square" alt="version">
  <img src="https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square" alt="license">
  <img src="https://img.shields.io/badge/Android-12%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="android">
  <a href="https://github.com/deepseek-ai/deepseek-harness">
    <img src="https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white" alt="powered by dsh">
  </a>
</p>

一个安静的番茄钟。待办、专注计时、锁机、日历、统计，都在一台手机上，不联网也能用。

> **⚠️ 关于这个项目：它主要由 AI 写成。**
> 代码由 AI 生成、由人（我）一句句提需求、测试、改 bug 推进。功能能跑，但结构不一定优雅，边缘情况不一定稳，出问题请别把它当成商业级产品。
> 数据都存本地，重要记录建议定期用「备份」导出。

## 截图

<img src="docs/screens/home.webp" width="49%"> <img src="docs/screens/focus.webp" width="49%">

<img src="docs/screens/lock.webp" width="49%">

## 功能

### 待办
- 三种类型：普通番茄钟 / 定目标 / 养习惯
- 三种计时：倒计时、正向计时、不计时（点一下直接打卡）
- 每条待办单独设时长、休息、轮数、提醒、背景图
- 四象限视图：标题旁小图标切换，长按拖拽换象限，完成项置灰划线
- 手动补录：忘记开计时也能补一段，只改结算日期，不计时待办直接记一条
- todo.txt 导入 / 导出：`(A)-(D)` 转四象限、`+项目` 转清单、支持 `dur/rounds/mode`

### 待办集
- 一组待办放在一起，可以设置整组的休息时长、连续执行
- 待办可以从别处挑进来，也能在集内排序

### 专注
- 圆环倒计时，暂停 / 继续 / 结束
- 顶部一言、右上角背景入口
- 应用集 + 专注屏蔽（可选）：通过 Shizuku 在专注时暂停分心应用，结束/休息/退出自动恢复
- 熄屏时钟：真黑背景、锁屏可见、防烧屏缓慢移位
- 计时结束自动进入休息，可配置自动开始

### 锁机
- 立刻锁机或设置多个定时时段（支持跨夜、选周几）
- 全屏覆盖，手势回桌面也会被盖住
- 需要无障碍 + 悬浮窗 + 使用情况访问权限

### 日历
- 月视图可折叠成周视图，左右滑翻月 / 翻周
- 每天格子上有小圆点表示当天待办进度，全部完成会变淡
- 点某天看当天安排，不计时的待办点一下打卡
- 右下角可直接新建待办

### AI 助手（可选，需要自己填 API）
- 支持 OpenAI 兼容格式（DeepSeek、Kimi、通义千问等）和 Anthropic Claude 官方格式
- 可以存多套配置（地址、模型、密钥、提示词），随时切换
- 聊天带上下文，太长自动丢掉最早的对话
- AI 按 todo.txt 语法生成待办后，一键勾选导入待办
- 人格提示词可看可改，也能一键恢复默认
- 思考深度可调（关 / 低 / 中 / 高），支持「获取模型」点选
- 消息可长按选择复制

### 统计与记录
- 累计 / 当日专注、日周月图、时段分布、最近七天
- 专注记录按天分组，可逐条删除

## 下载

到 [Releases](https://github.com/AABCD233/Yike/releases/latest) 下载 APK，覆盖安装即可升级。

> 上架进度与分发方式（IzzyOnDroid / F-Droid / 酷安）见 [docs/distribution.md](docs/distribution.md)。

## 权限说明

| 权限 | 用途 |
| --- | --- |
| 使用情况访问 | 判断当前前台应用，用于专注拦截和白名单 |
| 显示在其他应用上层 | 锁机覆盖层、悬浮计时球 |
| 无障碍 | 锁机时拉回被切走的界面（只做这一件事，不上传任何内容） |
| 通知 | 待办提醒、服务常驻通知 |

所有数据存在手机本地（`yike.db`），App 不联网；只有你自己开启的 AI 助手会把你输入的内容发给你填的服务商。

## 从源码构建

```bash
./gradlew assembleDebug
```

需要 JDK 21、Android SDK 37。仓库也配了 GitHub Actions，推 main 会自动出 APK。

## 规划中的功能

> 下面这些还没做，或者只做了一部分。顺序会按「真的会用」来排，不急着一口气加完。

### 近期（已完成项划掉）
- ~~**四象限**：待办页切到 2×2 视图，长按拖动卡片归到「重要且紧急 / 重要不紧急 / 不重要但紧急 / 不重要不紧急」~~ ✅ v1.7.0
- ~~**手动补录**：忘了开计时也能事后补一段专注时长（选待办、日期、分钟）~~ ✅
- **剩余补时**：番茄做到一半被打断，下次开始同一条待办时问「接着上次剩余 X 分钟 / 重新开始」
- ~~**倒计时天数**：考试、纪念日这类日子，剩几天一眼看到~~ ✅ 已做成「倒数日」页
- **每日目标**：给「定目标」补上每天该做多少，达成给个提示

### 中期
- ~~**日历视图**：月历回看哪天专注了多久、完成了什么~~ ✅ v2.0.0
- ~~**todo.txt 导入导出**：兼容 `(A) 日期 标题 +项目 @上下文` 的标准格式，`(A)-(D)` 映射四象限，导入时统一设一次计时参数~~ ✅ v1.7.0
- **专注备注**：结束时可写一句，专注记录里能看到
- **白噪音**：雨声、风扇、咖啡厅，和音乐并列
- ~~**WebDAV 备份**：自己填服务器地址、账号、密码，把 zip 备份传上去；不依赖任何第三方服务~~ ✅（手动上传/恢复已做，自动备份待做）
- ~~**周报 / 月报**：本周对比上周、最专注的时段~~ ✅（本周/本月对比、连续天数、最专注时段）
- ~~**按清单统计**~~ ✅

### 远期
- ~~**AI 助手**：用户自己填 API Key 和模型地址，用自然语言创建/调整待办、生成计划；AI 只负责生成结构，计时与提醒仍由本地负责~~ ✅ v2.0.0
- **桌面小组件**：今日专注时长、一键开始
- **成就徽章、专注森林**
- **课程表**
- **功能模块开关**：像系统设置那样把「日历 / 四象限 / 倒计时 / 习惯」等模块单独开关，关掉就从界面消失
- **自定义底栏**：底部只留自己常用的几页，其余收进「更多」

### 明确不做
- 账号与第三方云同步：数据始终由用户自己掌握
- 广告、统计 SDK

## 已知限制

- 「禁止桌面和多任务」依赖系统对无障碍的支持，部分 ROM 会残留短暂闪动
- 第三方应用没有系统权限，无法真正屏蔽 Home 手势；我们的做法是用常驻覆盖层盖住，观感上接近锁机

## 声明与致谢

「一刻」是一款独立开发的效率工具。功能设计参考了经典的番茄工作法，以及行业内同类应用的通用交互逻辑。

本项目的代码（除明确标注的第三方开源库外）、界面与图标均由 AI 辅助完成。

如你觉得本项目的设计有何不妥，请通过 Issue 联系开发者。

### 致谢

- 格言数据来自 [一言（Hitokoto）](https://hitokoto.cn)
- 部分界面思路参考了开源的番茄钟 [Tomato](https://github.com/nsh07/Tomato)（GPL-3.0）
- 界面基座 [KernelSU-Style-UI-Kit](https://github.com/chenaizhang/KernelSU-Style-UI-Kit)（GPL-3.0）

## 许可

界面基座来自 [KernelSU-Style-UI-Kit](https://github.com/chenaizhang/KernelSU-Style-UI-Kit)（GPL-3.0），因此本项目同样以 GPL-3.0 开源。
