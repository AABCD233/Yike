<p align="center">
  <img src="https://raw.githubusercontent.com/AABCD233/Yike/main/app/src/main/res/drawable-nodpi/ic_about_a1.png" width="120" alt="一刻">
</p>

<h1 align="center">一刻</h1>

<p align="center">
  <a href="https://github.com/AABCD233/Yike/releases/latest">
    <img src="https://img.shields.io/badge/%E4%B8%8B%E8%BD%BD-releases-4D6BFE?style=flat-square" alt="下载">
  </a>
  <img src="https://img.shields.io/badge/version-1.0.0-black?style=flat-square" alt="version">
  <img src="https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square" alt="license">
  <img src="https://img.shields.io/badge/Android-12%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="android">
  <a href="https://github.com/deepseek-ai/deepseek-harness">
    <img src="https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white" alt="powered by dsh">
  </a>
</p>

一个安静的番茄钟。待办、专注计时、锁机、统计，都在一台手机上，不联网也能用。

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

### 待办集
- 一组待办放在一起，可以设置整组的休息时长、连续执行
- 待办可以从别处挑进来，也能在集内排序

### 专注
- 圆环倒计时，暂停 / 继续 / 结束
- 顶部一言、右上角背景与白名单入口
- 熄屏时钟：真黑背景、锁屏可见、防烧屏缓慢移位
- 计时结束自动进入休息，可配置自动开始

### 锁机
- 立刻锁机或设置多个定时时段（支持跨夜、选周几）
- 全屏覆盖，手势回桌面也会被盖住
- 需要无障碍 + 悬浮窗 + 使用情况访问权限

### 统计与记录
- 累计 / 当日专注、日周月图、时段分布、最近七天
- 专注记录按天分组，可逐条删除

## 下载

到 [Releases](https://github.com/AABCD233/Yike/releases/latest) 下载 APK，覆盖安装即可升级。

## 权限说明

| 权限 | 用途 |
| --- | --- |
| 使用情况访问 | 判断当前前台应用，用于专注拦截和白名单 |
| 显示在其他应用上层 | 锁机覆盖层、悬浮计时球 |
| 无障碍 | 锁机时拉回被切走的界面（只做这一件事，不上传任何内容） |
| 通知 | 待办提醒、服务常驻通知 |

所有数据存在手机本地（`yike.db`），App 不联网。

## 从源码构建

```bash
./gradlew assembleDebug
```

需要 JDK 21、Android SDK 37。仓库也配了 GitHub Actions，推 main 会自动出 APK。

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
