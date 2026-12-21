# 一刻本机工具桥（私人功能）

让一刻 App 里的 AI 助手**自己调用工具**：模型仍是一刻里配置的模型，本目录提供的服务只负责执行命令、读写文件、抓网页、搜索和 ADB 手机操作，不是把问题外包给另一个模型。

## 安全与隔离

- 只监听 `127.0.0.1:18765`，只接受本机连接；需要请求头 `X-Bridge-Token`。
- 令牌、日志、pid 都在仓库外的 `/root/workspace/tools/yike-bridge-data/`（`chmod 600`），不会进入公开仓库。
- 一键 App 构建默认 `PRIVATE_AGENT=false`，正式 release 不显示「本机工具」设置入口。
- 只有手动触发的 GitHub Actions 构建可以传 `private_agent=true`，用来产出私人测试包。
- App 端会对系统设置/安装卸载、提权或系统级命令、手机操控类操作弹确认，其余自动执行。

## 启动

```sh
/root/workspace/TomatoPlan/tools/yike-bridge/start.sh
```

DSH 的 `/usr/local/bin/dsh` 启动钩子会在引擎启动时顺手拉起它。

## 在 App 里配置

1. 安装私人测试包（`PRIVATE_AGENT=true` 的构建）。
2. AI 设置页底部会出现「本机工具（私人构建）」。
3. 工具桥地址默认 `http://127.0.0.1:18765`；令牌在
   `/root/workspace/tools/yike-bridge-data/token`（不要把内容贴到聊天/公开仓库）。
4. 打开开关，点「测试连接」，应显示可用工具数量。

## 工具清单

- `ext_bash`：在 proot 里执行 bash 命令
- `ext_read_file` / `ext_write_file` / `ext_replace_in_file`：读写/替换文本文件
- `ext_list_dir` / `ext_glob` / `ext_grep`：列目录、找文件、搜内容
- `ext_web_fetch` / `ext_web_search`：抓网页、Bing 搜索
- `ext_phone_adb`：通过 ADB 在当前手机上执行 shell 命令（每次确认）

## 接口

- `GET /tools`：返回工具清单（需令牌）
- `POST /call`：`{"name":"ext_bash","arguments":{"command":"ls"}}`（需令牌）
