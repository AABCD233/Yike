#!/bin/sh
# 启动一刻本机工具桥（仅监听 127.0.0.1）
DIR="/root/workspace/TomatoPlan/tools/yike-bridge"
DATA="/root/workspace/tools/yike-bridge-data"
mkdir -p "$DATA"
cd "$DIR" || exit 0
if [ -f "$DATA/pid" ]; then
  OLD=$(cat "$DATA/pid" 2>/dev/null)
  if [ -n "$OLD" ] && kill -0 "$OLD" 2>/dev/null; then
    exit 0
  fi
fi
nohup python3 server.py >> "$DATA/server.log" 2>&1 &
echo $! > "$DATA/pid"
