#!/usr/bin/env python3
"""一刻 AI 的本机工具桥（私人功能）。

监听 127.0.0.1，提供工具清单与执行接口；只给一刻 App 使用。
不运行任何模型：模型由一刻自己配置和调用，这里只执行工具。

鉴权：请求头 X-Bridge-Token，值来自同目录 token 文件（首次启动自动生成）。
"""

from __future__ import annotations

import fnmatch
import glob
import hmac
import html
import json
import os
import re
import secrets
import shutil
import signal
import socket
import subprocess
import sys
import threading
import time
import urllib.parse
import urllib.request
from html.parser import HTMLParser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any

HOST = "127.0.0.1"
PORT = int(os.environ.get("YIKE_BRIDGE_PORT", "18765"))
DEFAULT_ROOT = os.environ.get("YIKE_BRIDGE_ROOT", "/root/workspace")
HERE = Path(__file__).resolve().parent
DATA_DIR = Path(os.environ.get("YIKE_BRIDGE_DATA", "/root/workspace/tools/yike-bridge-data"))
TOKEN_FILE = DATA_DIR / "token"
LOG_FILE = DATA_DIR / "server.log"

MAX_OUTPUT = 30000
MAX_FILE_CHARS = 100000
MAX_READ_BYTES = 4 * 1024 * 1024

_TOKEN = ""


def log(msg: str) -> None:
    line = f"{time.strftime('%Y-%m-%d %H:%M:%S')} {msg}\n"
    try:
        with open(LOG_FILE, "a", encoding="utf-8") as f:
            f.write(line)
    except Exception:
        pass


def load_token() -> str:
    if TOKEN_FILE.exists():
        t = TOKEN_FILE.read_text(encoding="utf-8").strip()
        if t:
            return t
    t = secrets.token_hex(24)
    TOKEN_FILE.write_text(t + "\n", encoding="utf-8")
    try:
        os.chmod(TOKEN_FILE, 0o600)
    except Exception:
        pass
    return t


def clip(text: str, limit: int = MAX_OUTPUT) -> str:
    text = text if isinstance(text, str) else str(text)
    if len(text) <= limit:
        return text
    return text[:limit] + f"\n…（输出超过 {limit} 字，已截断）"


def resolve_path(p: str) -> str:
    if not p or not p.strip():
        return DEFAULT_ROOT
    q = os.path.expanduser(p.strip())
    if not os.path.isabs(q):
        q = os.path.join(DEFAULT_ROOT, q)
    return os.path.abspath(q)


def run_cmd(cmd: list[str], cwd: str | None = None, timeout: int = 60,
            env: dict[str, str] | None = None) -> tuple[int, str, bool]:
    try:
        proc = subprocess.Popen(
            cmd,
            cwd=cwd or DEFAULT_ROOT,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            stdin=subprocess.DEVNULL,
            text=True,
            errors="replace",
            env=env,
            start_new_session=True,
        )
    except Exception as e:
        return 127, f"无法启动命令：{e}", False
    timed_out = False
    try:
        out, _ = proc.communicate(timeout=timeout)
    except subprocess.TimeoutExpired:
        timed_out = True
        try:
            os.killpg(os.getpgid(proc.pid), signal.SIGKILL)
        except Exception:
            run_cmd_kill(proc)
        try:
            out, _ = proc.communicate(timeout=5)
        except Exception:
            out = ""
    code = proc.returncode if proc.returncode is not None else -9
    return code, out or "", timed_out


def run_cmd_kill(proc: subprocess.Popen) -> None:
    try:
        proc.kill()
    except Exception:
        pass


def schema(required: list[str], props: dict[str, Any]) -> dict[str, Any]:
    return {"type": "object", "properties": props, "required": required}


def p(type_: str, desc: str, **extra: Any) -> dict[str, Any]:
    d: dict[str, Any] = {"type": type_, "description": desc}
    d.update(extra)
    return d


# ---------------- 工具实现 ----------------


def tool_bash(args: dict[str, Any]) -> str:
    command = str(args.get("command", "")).strip()
    if not command:
        raise ValueError("command 不能为空")
    workdir = resolve_path(str(args.get("workdir") or DEFAULT_ROOT))
    if not os.path.isdir(workdir):
        raise ValueError(f"工作目录不存在：{workdir}")
    try:
        timeout = int(args.get("timeout_sec", 60))
    except Exception:
        timeout = 60
    timeout = max(1, min(300, timeout))
    code, out, timed_out = run_cmd(["/bin/bash", "-lc", command], cwd=workdir, timeout=timeout)
    head = f"退出码 {code}" + ("（超时，已终止）" if timed_out else "")
    return clip(head + "\n" + out)


def tool_read_file(args: dict[str, Any]) -> str:
    path = resolve_path(str(args.get("path", "")))
    if not os.path.exists(path):
        raise FileNotFoundError(f"文件不存在：{path}")
    if os.path.isdir(path):
        raise IsADirectoryError(f"这是目录，不是文件：{path}")
    size = os.path.getsize(path)
    if size > MAX_READ_BYTES:
        raise ValueError(f"文件太大（{size} 字节，超过 {MAX_READ_BYTES} 字节上限）")
    raw = open(path, "rb").read()
    if b"\x00" in raw[:4096]:
        raise ValueError(f"看起来是二进制文件：{path}")
    text = raw.decode("utf-8", errors="replace").replace("\r\n", "\n")
    lines = text.split("\n")
    try:
        offset = max(1, int(args.get("offset", 1)))
    except Exception:
        offset = 1
    try:
        limit = max(1, min(2000, int(args.get("limit", 400))))
    except Exception:
        limit = 400
    chunk = lines[offset - 1: offset - 1 + limit]
    numbered = "\n".join(f"{offset + i:5d} | {line}" for i, line in enumerate(chunk))
    if not numbered:
        numbered = "（没有内容）"
    return clip(f"{path}（共 {len(lines)} 行，显示第 {offset} 行起）\n{numbered}")


def tool_write_file(args: dict[str, Any]) -> str:
    path = resolve_path(str(args.get("path", "")))
    content = str(args.get("content", ""))
    append = bool(args.get("append", False))
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    mode = "a" if append else "w"
    with open(path, mode, encoding="utf-8") as f:
        f.write(content)
    return f"已{'追加' if append else '写入'} {path}（{len(content)} 字）"


def tool_replace_in_file(args: dict[str, Any]) -> str:
    path = resolve_path(str(args.get("path", "")))
    old = str(args.get("old", ""))
    new = str(args.get("new", ""))
    if not old:
        raise ValueError("old 不能为空")
    if not os.path.isfile(path):
        raise FileNotFoundError(f"文件不存在：{path}")
    text = open(path, "r", encoding="utf-8", errors="replace").read()
    count = text.count(old)
    if count == 0:
        raise ValueError("文件里没有找到要替换的内容")
    if args.get("replace_all"):
        text = text.replace(old, new)
    else:
        text = text.replace(old, new, 1)
    open(path, "w", encoding="utf-8").write(text)
    return f"已替换 {path}（{'全部 ' if args.get('replace_all') else ''}{count if args.get('replace_all') else 1} 处）"


def tool_list_dir(args: dict[str, Any]) -> str:
    path = resolve_path(str(args.get("path") or DEFAULT_ROOT))
    if not os.path.isdir(path):
        raise NotADirectoryError(f"目录不存在：{path}")
    entries = []
    try:
        for name in sorted(os.listdir(path)):
            full = os.path.join(path, name)
            try:
                st = os.stat(full)
                kind = "dir" if os.path.isdir(full) else "file"
                entries.append(f"{kind:4s} {st.st_size:10d}  {name}")
            except Exception:
                entries.append(f"???? {0:10d}  {name}")
    except PermissionError as e:
        raise ValueError(str(e))
    if len(entries) > 300:
        entries = entries[:300] + [f"…（还有 {len(entries) - 300} 项未显示）"]
    return clip(f"{path}\n" + ("\n".join(entries) if entries else "（空目录）"))


def tool_grep(args: dict[str, Any]) -> str:
    pattern = str(args.get("pattern", ""))
    if not pattern:
        raise ValueError("pattern 不能为空")
    base = resolve_path(str(args.get("path") or DEFAULT_ROOT))
    include = str(args.get("include") or "")
    try:
        regex = re.compile(pattern)
    except re.error as e:
        raise ValueError(f"正则表达式不合法：{e}")
    if os.path.isfile(base):
        files = [base]
    else:
        files = []
        for root, dirs, names in os.walk(base):
            dirs[:] = [d for d in dirs if d not in (".git", "node_modules", "__pycache__", ".gradle", "build")]
            for n in names:
                if include and not fnmatch.fnmatch(n, include):
                    continue
                files.append(os.path.join(root, n))
            if len(files) > 3000:
                break
    found = 0
    out: list[str] = []
    for f in files[:3000]:
        try:
            if os.path.getsize(f) > 2 * 1024 * 1024:
                continue
            raw = open(f, "rb").read(2 * 1024 * 1024)
            if b"\x00" in raw[:4096]:
                continue
            for i, line in enumerate(raw.decode("utf-8", errors="replace").splitlines(), 1):
                if regex.search(line):
                    out.append(f"{f}:{i}: {line[:500]}")
                    found += 1
                    if found >= 200:
                        break
        except Exception:
            continue
        if found >= 200:
            break
    if not out:
        return "没有匹配"
    return clip("\n".join(out) + (f"\n…（共至少 {found} 条，达到上限）" if found >= 200 else ""))


def tool_glob(args: dict[str, Any]) -> str:
    pattern = str(args.get("pattern", ""))
    if not pattern:
        raise ValueError("pattern 不能为空")
    base = resolve_path(str(args.get("path") or DEFAULT_ROOT))
    full = pattern if os.path.isabs(pattern) else os.path.join(base, pattern)
    matches = sorted(glob.glob(full, recursive=True))[:300]
    if not matches:
        return "没有匹配的文件"
    return clip("\n".join(matches))


class _TextExtractor(HTMLParser):
    def __init__(self) -> None:
        super().__init__()
        self.parts: list[str] = []
        self._skip = 0

    def handle_starttag(self, tag: str, attrs: Any) -> None:
        if tag.lower() in ("script", "style", "noscript", "svg"):
            self._skip += 1
        elif tag.lower() in ("br", "p", "div", "li", "tr", "h1", "h2", "h3", "h4"):
            self.parts.append("\n")

    def handle_endtag(self, tag: str) -> None:
        if tag.lower() in ("script", "style", "noscript", "svg"):
            self._skip = max(0, self._skip - 1)

    def handle_data(self, data: str) -> None:
        if self._skip == 0:
            self.parts.append(data)


def html_to_text(raw: str) -> str:
    parser = _TextExtractor()
    try:
        parser.feed(raw)
    except Exception:
        pass
    text = "".join(parser.parts)
    text = re.sub(r"[ \t]+", " ", text)
    text = re.sub(r"\n{3,}", "\n\n", text)
    return "\n".join(line.strip() for line in text.splitlines()).strip()


def tool_web_fetch(args: dict[str, Any]) -> str:
    url = str(args.get("url", "")).strip()
    if not url:
        raise ValueError("url 不能为空")
    parsed = urllib.parse.urlparse(url)
    if parsed.scheme not in ("http", "https"):
        raise ValueError("只支持 http/https")
    try:
        limit = max(500, min(30000, int(args.get("max_chars", 20000))))
    except Exception:
        limit = 20000
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Safari/537.36",
            "Accept": "text/html,application/xhtml+xml,application/json,text/plain;q=0.9,*/*;q=0.5",
        },
    )
    with urllib.request.urlopen(req, timeout=25) as resp:
        ctype = resp.headers.get("Content-Type", "")
        raw = resp.read(3 * 1024 * 1024)
        charset = resp.headers.get_content_charset() or "utf-8"
    text = raw.decode(charset, errors="replace")
    if "html" in ctype.lower() or text.lstrip().lower().startswith("<!doctype html") or "<html" in text[:2000].lower():
        text = html_to_text(text)
    return clip(f"URL: {url}\n\n{text}", limit)


def tool_web_search(args: dict[str, Any]) -> str:
    query = str(args.get("query", "")).strip()
    if not query:
        raise ValueError("query 不能为空")
    url = "https://www.bing.com/search?q=" + urllib.parse.quote(query)
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120 Safari/537.36",
            "Accept-Language": "zh-CN,zh;q=0.9,en;q=0.6",
        },
    )
    with urllib.request.urlopen(req, timeout=25) as resp:
        raw = resp.read(3 * 1024 * 1024).decode(resp.headers.get_content_charset() or "utf-8", errors="replace")
    items: list[tuple[str, str, str]] = []
    for block in re.findall(r'<li class="b_algo".*?</li>', raw, flags=re.S)[:8]:
        m = re.search(r'<h2[^>]*>\s*<a[^>]*href="([^"]+)"[^>]*>(.*?)</a>', block, flags=re.S)
        if not m:
            continue
        link = html.unescape(m.group(1))
        title = html.unescape(re.sub(r"<[^>]+>", "", m.group(2))).strip()
        snip_m = re.search(r"<p[^>]*>(.*?)</p>", block, flags=re.S)
        snippet = html.unescape(re.sub(r"<[^>]+>", "", snip_m.group(1))).strip() if snip_m else ""
        items.append((title, link, snippet))
    if not items:
        return "没有解析到搜索结果。可以改用 web_fetch 直接抓取网页。"
    lines = []
    for i, (title, link, snippet) in enumerate(items, 1):
        lines.append(f"{i}. {title}\n   {link}\n   {snippet}")
    return clip("\n".join(lines))


def _adb_serial() -> str:
    env = os.environ.get("YIKE_ADB_SERIAL")
    if env:
        return env
    try:
        code, out, _ = run_cmd(["adb", "devices"], timeout=10)
        for line in out.splitlines()[1:]:
            parts = line.split()
            if len(parts) >= 2 and parts[1] == "device":
                return parts[0]
    except Exception:
        pass
    return "127.0.0.1:1145"


def tool_phone_adb(args: dict[str, Any]) -> str:
    command = str(args.get("command", "")).strip()
    if not command:
        raise ValueError("command 不能为空")
    try:
        timeout = max(1, min(120, int(args.get("timeout_sec", 30))))
    except Exception:
        timeout = 30
    serial = _adb_serial()
    code, out, timed_out = run_cmd(
        ["adb", "-s", serial, "shell", command],
        cwd=DEFAULT_ROOT,
        timeout=timeout,
        env={**os.environ, "HOME": os.environ.get("HOME", "/root")},
    )
    return clip(f"ADB({serial}) 退出码 {code}" + ("（超时）" if timed_out else "") + "\n" + out)


# ---------------- 工具清单 ----------------

TOOLS: list[dict[str, Any]] = [
    {
        "name": "ext_bash",
        "description": "在手机上的 proot Ubuntu 环境中执行 bash 命令（默认工作目录 /root/workspace）。可以运行 Python/Node/脚本、处理文件、执行 git 等。可能需要较长时间时设 timeout_sec。",
        "parameters": schema(["command"], {
            "command": p("string", "要执行的 bash 命令"),
            "workdir": p("string", "工作目录，默认 /root/workspace"),
            "timeout_sec": p("integer", "超时秒数，1-300，默认 60"),
        }),
        "danger": False,
    },
    {
        "name": "ext_read_file",
        "description": "读取本机 proot 里的文本文件（带行号和行号范围）。",
        "parameters": schema(["path"], {
            "path": p("string", "文件路径；相对路径从 /root/workspace 算"),
            "offset": p("integer", "起始行号（从 1 开始）"),
            "limit": p("integer", "最多读多少行，默认 400，最大 2000"),
        }),
        "danger": False,
    },
    {
        "name": "ext_write_file",
        "description": "写入本机 proot 里的文本文件，会创建父目录；默认覆盖，append=true 则追加。",
        "parameters": schema(["path", "content"], {
            "path": p("string", "文件路径"),
            "content": p("string", "要写入的完整文本"),
            "append": p("boolean", "true 表示追加，默认覆盖"),
        }),
        "danger": False,
    },
    {
        "name": "ext_replace_in_file",
        "description": "在文本文件里把 old 替换成 new；默认只替换第一处，replace_all=true 替换全部。",
        "parameters": schema(["path", "old", "new"], {
            "path": p("string", "文件路径"),
            "old": p("string", "要查找的原文片段"),
            "new": p("string", "替换成的新片段"),
            "replace_all": p("boolean", "是否替换全部，默认 false"),
        }),
        "danger": False,
    },
    {
        "name": "ext_list_dir",
        "description": "列出本机 proot 一个目录里的文件（名称、类型、大小）。",
        "parameters": schema([], {"path": p("string", "目录路径")}),
        "danger": False,
    },
    {
        "name": "ext_grep",
        "description": "在指定目录/文件里按正则搜索内容，返回 文件:行号: 内容。",
        "parameters": schema(["pattern"], {
            "pattern": p("string", "正则表达式"),
            "path": p("string", "搜索的目录或文件，默认 /root/workspace"),
            "include": p("string", "只搜索文件名的通配符，例如 *.kt"),
        }),
        "danger": False,
    },
    {
        "name": "ext_glob",
        "description": "按通配符查找文件，例如 **/*.kt；返回匹配路径。",
        "parameters": schema(["pattern"], {
            "pattern": p("string", "glob 通配符"),
            "path": p("string", "起始目录，默认 /root/workspace"),
        }),
        "danger": False,
    },
    {
        "name": "ext_web_fetch",
        "description": "抓取一个 http/https 网页并提取正文文本。",
        "parameters": schema(["url"], {
            "url": p("string", "要抓取的网址"),
            "max_chars": p("integer", "最多返回多少字，默认 20000"),
        }),
        "danger": False,
    },
    {
        "name": "ext_web_search",
        "description": "用 Bing 搜索网页，返回标题、链接和摘要。",
        "parameters": schema(["query"], {"query": p("string", "搜索关键词")}),
        "danger": False,
    },
    {
        "name": "ext_phone_adb",
        "description": "通过 ADB 在当前手机上执行 shell 命令（手机操控类操作，例如 input tap/swipe、uiautomator dump、am、pm、settings）。每次调用前都会让用户确认。",
        "parameters": schema(["command"], {
            "command": p("string", "adb shell 里执行的命令"),
            "timeout_sec": p("integer", "超时秒数，1-120，默认 30"),
        }),
        "danger": True,
    },
]

TOOL_FUNCS = {
    "ext_bash": tool_bash,
    "ext_read_file": tool_read_file,
    "ext_write_file": tool_write_file,
    "ext_replace_in_file": tool_replace_in_file,
    "ext_list_dir": tool_list_dir,
    "ext_grep": tool_grep,
    "ext_glob": tool_glob,
    "ext_web_fetch": tool_web_fetch,
    "ext_web_search": tool_web_search,
    "ext_phone_adb": tool_phone_adb,
}


class Handler(BaseHTTPRequestHandler):
    server_version = "YikeBridge/1"

    def log_message(self, fmt: str, *args: Any) -> None:
        log(f"{self.client_address[0]} {fmt % args}")

    def _json(self, code: int, obj: dict[str, Any]) -> None:
        data = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def _check_auth(self) -> bool:
        given = self.headers.get("X-Bridge-Token", "")
        if not _TOKEN or not hmac.compare_digest(given, _TOKEN):
            self._json(403, {"ok": False, "error": "令牌不对"})
            return False
        return True

    def do_GET(self) -> None:
        if self.path == "/health":
            self._json(200, {"ok": True, "service": "yike-bridge", "tools": len(TOOLS)})
            return
        if not self._check_auth():
            return
        if self.path == "/tools":
            self._json(200, {"ok": True, "tools": TOOLS})
            return
        self._json(404, {"ok": False, "error": "没有这个路径"})

    def do_POST(self) -> None:
        if not self._check_auth():
            return
        if self.path != "/call":
            self._json(404, {"ok": False, "error": "没有这个路径"})
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0 or length > 2 * 1024 * 1024:
                raise ValueError("请求体为空或过大")
            body = json.loads(self.rfile.read(length).decode("utf-8"))
            name = str(body.get("name", ""))
            args = body.get("arguments") or {}
            if not isinstance(args, dict):
                raise ValueError("arguments 必须是 JSON 对象")
            fn = TOOL_FUNCS.get(name)
            if fn is None:
                raise ValueError(f"未知工具：{name}")
            log(f"call {name}")
            result = fn(args)
            self._json(200, {"ok": True, "content": result})
        except Exception as e:
            self._json(200, {"ok": False, "error": str(e)[:1000]})


def main() -> None:
    global _TOKEN
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    _TOKEN = load_token()
    log(f"bridge starting on {HOST}:{PORT}, root={DEFAULT_ROOT}, tools={len(TOOLS)}")
    httpd = ThreadingHTTPServer((HOST, PORT), Handler)
    httpd.daemon_threads = True
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        httpd.server_close()


if __name__ == "__main__":
    main()
