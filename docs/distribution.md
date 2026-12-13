# 上架与分发

## 现在的问题

- 只靠 GitHub Release 分发，国内用户实际用不上（要能开 GitHub、要允许未知来源、要手动更新）
- 应用名「一刻」太通用，商店搜索没有品牌位
- 仓库里公开了签名私钥（`keystore/yike.p12` + `storePassword`），既是安全问题，也会让 F-Droid / IzzyOnDroid 拒绝收录

## 路线（短期 → 长期）

### 1. IzzyOnDroid（最现实，几天到几周）

它不自己编译，直接抓我们 GitHub Release 里签名好的 APK，做防病毒/追踪器扫描后放进它的 F-Droid 仓库。
用户装一次它的仓库地址，之后就能像 F-Droid 一样自动更新。

提交方式：在 https://github.com/IzzyOnDroid/repo/issues 新建 issue，标题写
`Request: com.yike.focus (Yike)`，正文用下面这段：

```
App name: 一刻 (Yike)
Package ID: com.yike.focus
Source code: https://github.com/AABCD233/Yike
License: GPL-3.0
Issue tracker: https://github.com/AABCD233/Yike/issues
Releases (APK): https://github.com/AABCD233/Yike/releases
Categories: Productivity
Summary (zh): 本地番茄钟 + 待办 + 锁机，无账号无广告
Summary (en): Local pomodoro, todos and app lock. No account, no ads.

Additional notes:
- No proprietary dependencies. Uses Shizuku (Apache-2.0) optionally; Shizuku itself
  is not bundled, the app only talks to it if the user has it installed.
- No analytics, no crash reporting, no tracking SDKs.
- Fastlane metadata is in fastlane/metadata/android/.
```

前置条件（必须先做）：
- 收紧签名私钥（见下）
- 打出 tag 的 Release 里 APK 名固定、可下载
- fastlane 里有截图（`fastlane/metadata/android/zh-CN/images/phoneScreenshots/`）

### 2. F-Droid 官方仓库（慢，且当前有硬门槛）

F-Droid 在**它自己的构建服务器**上从源码编译，因此要求：

- 能用它支持的构建链编译。我们现在是 AGP 9.4.1 + compileSdk 37，**明显超前于 fdroiddata 的构建服务器**，大概率直接失败
- 仓库里不能有预编译二进制（现在有 APK 产物和 keystore，需要清掉）
- 必须从 git tag 构建

所以 F-Droid 官方仓库建议**等构建链稳定下来再做**（把 compileSdk 降到 F-Droid 支持的范围，或等它们升级）。短期内别把希望放这里。

提交位置：https://gitlab.com/fdroid/fdroiddata 的 MR，元数据文件 `metadata/com.yike.focus.yml`。

### 3. 国内渠道

- **酷安**：需要持续更新动态和应用集收录，标题别只写「一刻」，加上「番茄钟/待办」等关键词
- **少数派、V2EX、即刻**：适合发「我做了个全本地的番茄钟」这种过程贴，转化比纯宣传好
- 应用商店上架需要软著，成本高，暂时不做

## 签名私钥（重要）

现状：`keystore/yike.p12` 和口令都提交在公开仓库里。任何拿到仓库的人都能签一个能覆盖安装我们用户的 APK。

正确做法：

1. 新建密钥：
   ```
   keytool -genkeypair -v -keystore yike.p12 -alias yike \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -storetype PKCS12 -storepass '<新口令>' -keypass '<新口令>' \
     -dname "CN=Yike, O=AABCD233, C=CN"
   ```
2. 转成 base64：`base64 -w0 yike.p12 > yike.b64`
3. GitHub 仓库 Settings → Secrets 加 `KEYSTORE_B64`、`KEYSTORE_PASS`、`KEY_ALIAS`
4. `app/build.gradle.kts` 改成从环境变量读，CI 里先 `base64 -d` 写出 keystore
5. 从仓库删除 `keystore/`，加入 `.gitignore`
6. 老用户需要卸载重装一次（签名变了），发版说明里写清楚

签名的 SHA-256 要记在 README，方便用户核对。
