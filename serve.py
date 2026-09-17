# -*- coding: utf-8 -*-
"""
哈基币挖矿平台 —— 零依赖运行入口（仅用 Python 标准库）
=======================================================

如果不想安装 Flask，直接运行：

    python serve.py

然后访问 http://127.0.0.1:5000 （端口可用环境变量 PORT 修改）。

提供与 app.py 完全一致的接口：
    GET  /                 网页端挖矿平台
    POST /api/hakima       编码任意文本为哈基码
    POST /api/mine         挖矿（工作量证明）
    GET  /api/state        链上统计
    POST /api/reset        重置链
"""

import json
import os
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse

from hakima import DEFAULT_DIFFICULTY, HAKIMA_ALPHABET, HakimaChain, hakima

ROOT = os.path.dirname(os.path.abspath(__file__))
TEMPLATE = os.path.join(ROOT, "templates", "index.html")
STATIC_DIR = os.path.join(ROOT, "static")

WEB_MAX_DIFFICULTY = 4

CONTENT_TYPES = {
    ".html": "text/html; charset=utf-8",
    ".css": "text/css; charset=utf-8",
    ".js": "application/javascript; charset=utf-8",
    ".json": "application/json; charset=utf-8",
    ".svg": "image/svg+xml",
    ".png": "image/png",
    ".ico": "image/x-icon",
}

# 全局唯一的链（内存态，重启即重置——教学演示用）
chain = HakimaChain()


class Handler(BaseHTTPRequestHandler):
    # ---- 基础工具 --------------------------------------------------------
    def _send_json(self, obj, status=200):
        body = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _read_json(self):
        length = int(self.headers.get("Content-Length") or 0)
        if not length:
            return {}
        try:
            return json.loads(self.rfile.read(length).decode("utf-8"))
        except Exception:
            return {}

    def _serve_file(self, path):
        try:
            with open(path, "rb") as f:
                body = f.read()
        except OSError:
            return self._send_json({"success": False, "error": "not found"}, 404)
        ext = os.path.splitext(path)[1].lower()
        ctype = CONTENT_TYPES.get(ext, "application/octet-stream")
        self.send_response(200)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _serve_static(self, rel):
        safe = os.path.normpath(rel).replace("\\", "/")
        if safe.startswith("/") or safe.startswith("../"):
            return self._send_json({"success": False, "error": "forbidden"}, 403)
        return self._serve_file(os.path.join(STATIC_DIR, safe))

    # ---- 路由 ------------------------------------------------------------
    def do_GET(self):
        path = urlparse(self.path).path
        if path in ("/", "/index.html"):
            return self._serve_file(TEMPLATE)
        if path == "/api/state":
            return self._send_json(chain.get_state())
        if path.startswith("/static/"):
            return self._serve_static(path[len("/static/"):])
        return self._send_json({"success": False, "error": "not found"}, 404)

    def do_POST(self):
        global chain
        path = urlparse(self.path).path
        data = self._read_json()

        if path == "/api/hakima":
            text = data.get("text", "")
            length = max(1, min(int(data.get("length", 64)), 512))
            return self._send_json({
                "success": True,
                "input": text,
                "hash": hakima(text, length),
                "length": length,
                "alphabet": HAKIMA_ALPHABET,
            })

        if path == "/api/mine":
            miner = (data.get("miner") or "匿名矿工").strip()[:40]
            message = (data.get("message") or "").strip()[:500] or "空区块"
            difficulty = max(1, min(int(data.get("difficulty", DEFAULT_DIFFICULTY)),
                                    WEB_MAX_DIFFICULTY))
            block = chain.mine_block(message, miner, difficulty)
            if block is None:
                return self._send_json({
                    "success": False,
                    "error": "挖矿失败：在尝试上限内没有找到满足条件的 nonce，请降低难度后重试。",
                }, 422)
            return self._send_json({"success": True, "block": block,
                                    "state": chain.get_state()})

        if path == "/api/reset":
            chain = HakimaChain()
            return self._send_json({"success": True, "state": chain.get_state()})

        return self._send_json({"success": False, "error": "not found"}, 404)

    def log_message(self, fmt, *args):
        pass  # 静默访问日志


def main():
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
    port = int(os.environ.get("PORT", "5000"))
    server = ThreadingHTTPServer(("0.0.0.0", port), Handler)
    print(f"🐶 哈基币挖矿平台已启动: http://127.0.0.1:{port}  (Ctrl+C 停止)")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n已停止。")


if __name__ == "__main__":
    main()
