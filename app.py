# -*- coding: utf-8 -*-
"""
哈基币挖矿平台 —— Flask 后端
============================

运行方式：``python app.py`` 然后访问 http://127.0.0.1:5000

接口：
    GET  /              网页端挖矿平台
    POST /api/hakima    把任意文本编码为哈基码
    POST /api/mine      挖矿（工作量证明），成功发放哈基币
    GET  /api/state     链上统计（余额、难度、最新区块）
    POST /api/reset     重置整条链（演示用）
"""

import os

from flask import Flask, jsonify, render_template, request

from hakima import (
    DEFAULT_DIFFICULTY,
    HAKIMA_ALPHABET,
    HakimaChain,
    hakima,
)

app = Flask(__name__)

# 全局唯一的链（内存态，重启即重置——教学演示用）
chain = HakimaChain()

# Web 端为避免请求过慢，把难度上限控制在 4（核心函数本身支持到 6）
WEB_MAX_DIFFICULTY = 4


@app.route("/")
def index():
    return render_template("index.html")


@app.route("/api/hakima", methods=["POST"])
def api_hakima():
    """编码：任意文本 -> 哈基码。"""
    data = request.get_json(silent=True) or {}
    text = data.get("text", "")
    if not isinstance(text, str):
        return jsonify({"success": False, "error": "text 必须是字符串"}), 400

    length = int(data.get("length", 64))
    length = max(1, min(length, 512))

    return jsonify({
        "success": True,
        "input": text,
        "hash": hakima(text, length),
        "length": length,
        "alphabet": HAKIMA_ALPHABET,
    })


@app.route("/api/mine", methods=["POST"])
def api_mine():
    """挖矿：对 内容 做工作量证明，成功后发放哈基币。"""
    data = request.get_json(silent=True) or {}
    miner = (data.get("miner") or "匿名矿工").strip()[:40]
    message = (data.get("message") or "").strip()[:500] or "空区块"

    difficulty = int(data.get("difficulty", DEFAULT_DIFFICULTY))
    difficulty = max(1, min(difficulty, WEB_MAX_DIFFICULTY))

    block = chain.mine_block(message, miner, difficulty)
    if block is None:
        return jsonify({
            "success": False,
            "error": "挖矿失败：在尝试上限内没有找到满足条件的 nonce，请降低难度后重试。",
        }), 422

    return jsonify({"success": True, "block": block, "state": chain.get_state()})


@app.route("/api/state")
def api_state():
    return jsonify(chain.get_state())


@app.route("/api/reset", methods=["POST"])
def api_reset():
    """重置链（演示用，生产环境请删除）。"""
    global chain
    chain = HakimaChain()
    return jsonify({"success": True, "state": chain.get_state()})


if __name__ == "__main__":
    port = int(os.environ.get("PORT", "5000"))
    # threaded=True 让并发请求可进来；挖矿本身由 HakimaChain.lock 串行化
    app.run(host="0.0.0.0", port=port, debug=False, threaded=True)
