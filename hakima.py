# -*- coding: utf-8 -*-
"""
哈基码 (Hakima Code) 与 哈基币挖矿
==================================

一个使用 **64 个字符** 作为字母表、类似哈希函数的“哈基码”编码函数，
以及基于它的 **工作量证明 (Proof-of-Work)** 挖矿机制（参考比特币挖矿）。

核心设计
--------
1. 哈基码 ``hakima(data, length=64)`` 是确定性的单向编码函数：
   对输入做 SHA-256 并映射到 64 字符字母表，输出固定长度、雪崩效应明显、不可逆。

2. 挖矿规则（“哈基码编码后最后几位和自身重合”）：
   给定“自身”文本 ``self_str``（例如：上一区块哈希 + 挖矿内容），
   寻找 nonce 使得

       hakima(self_str + "|" + nonce) 的末尾 difficulty 位
       == normalize(self_str) 的末尾 difficulty 位

   找到即可获得 ``基础奖励 × 难度`` 个哈基币。难度每 +1，期望尝试次数 ×64，
   与比特币“找到以若干 0 开头的哈希”是同一个原理（这里换成“尾部和自身重合”）。

3. ``HakimaChain`` 用上面的规则把每个区块串成一条迷你区块链：
   每个区块记录上一区块哈希，从而保证顺序不可篡改（教学演示用）。

⚠️ 仅用于学习 / 娱乐。哈基码不是安全哈希，哈基币也不是真正的加密货币。
"""

from __future__ import annotations

import base64
import hashlib
import threading
import time

# ---------------------------------------------------------------------------
# 常量
# ---------------------------------------------------------------------------

# 64 字符字母表（URL 安全，类似 Base64url，可自行改写成任意 64 个字符）
HAKIMA_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
ALPHABET_SIZE = len(HAKIMA_ALPHABET)          # 64

DEFAULT_LENGTH = 64                            # 哈基码默认长度（64 个字符）
DEFAULT_DIFFICULTY = 2                         # 默认难度：尾部重合 2 位
MAX_DIFFICULTY = 6                             # 核心函数允许的最大难度
MAX_ATTEMPTS = 25_000_000                      # 挖矿最大尝试次数（防死循环）
REWARD_BASE = 10                               # 基础奖励（哈基币）

# 每个 32 字节 SHA-256 块经 URL-safe base64 后（去掉 '='）可得到 43 个字符
_CHARS_PER_BLOCK = 43


# ---------------------------------------------------------------------------
# 哈基码编码函数
# ---------------------------------------------------------------------------

def _hakima_bytes(raw: bytes, length: int = DEFAULT_LENGTH) -> str:
    """对字节流计算哈基码（内部实现，便于挖矿热循环复用）。"""
    if length < 1:
        raise ValueError("length 必须 >= 1")

    seed = hashlib.sha256(raw).digest()
    parts = []
    counter = 0
    # 每个 SHA-256 块能提供 43 个字母表字符，不够就继续派生新的块
    while len(parts) * _CHARS_PER_BLOCK < length:
        block = hashlib.sha256(seed + counter.to_bytes(4, "big")).digest()
        parts.append(base64.urlsafe_b64encode(block).decode("ascii").rstrip("="))
        counter += 1
    return "".join(parts)[:length]


def hakima(data, length: int = DEFAULT_LENGTH) -> str:
    """计算 ``data`` 的哈基码：64 字符字母表、固定长度、单向、确定性。

    参数
    ----
    data : str | bytes
        要编码的原始内容（支持中文等任意 UTF-8 文本）。
    length : int
        输出长度，默认 64。

    返回
    ----
    str : 只由 HAKIMA_ALPHABET 中字符组成的哈基码。
    """
    if isinstance(data, str):
        raw = data.encode("utf-8")
    elif isinstance(data, (bytes, bytearray, memoryview)):
        raw = bytes(data)
    else:
        raw = str(data).encode("utf-8")
    return _hakima_bytes(raw, length)


def normalize(text: str) -> str:
    """把任意文本映射到 64 字符字母表。

    已在字母表中的字符保持不变（这样 ASCII 文本的“尾部”就是字面量），
    其余字符（如中文、标点、emoji）用 SHA-256 后取低 6 位映射到字母表。
    用于生成“自身重合”的目标尾串，保证任意语言都能挖矿。
    """
    out = []
    for ch in text:
        if ch in HAKIMA_ALPHABET:
            out.append(ch)
        else:
            byte = hashlib.sha256(ch.encode("utf-8")).digest()[0]
            out.append(HAKIMA_ALPHABET[byte & 0x3F])  # 0..63
    return "".join(out)


# ---------------------------------------------------------------------------
# 工作量证明（挖矿）
# ---------------------------------------------------------------------------

def mine(self_str: str, difficulty: int = DEFAULT_DIFFICULTY,
         max_attempts: int = MAX_ATTEMPTS) -> dict:
    """工作量证明：寻找 nonce 使哈基码尾部和“自身”尾部重合。

    规则：``hakima(self_str + "|" + nonce)`` 的末尾 ``difficulty`` 位
    必须等于 ``normalize(self_str)`` 的末尾 ``difficulty`` 位。

    返回一个 dict，成功时包含 nonce / hash / target / attempts / elapsed。
    """
    difficulty = max(1, min(int(difficulty), MAX_DIFFICULTY))
    target = normalize(self_str)[-difficulty:]

    prefix = (self_str + "|").encode("utf-8")
    start = time.perf_counter()
    nonce = 0

    while nonce <= max_attempts:
        h = _hakima_bytes(prefix + str(nonce).encode("ascii"), DEFAULT_LENGTH)
        if h[-difficulty:] == target:
            return {
                "success": True,
                "nonce": nonce,
                "hash": h,
                "target": target,
                "difficulty": difficulty,
                "attempts": nonce + 1,
                "elapsed": round(time.perf_counter() - start, 4),
            }
        nonce += 1

    return {
        "success": False,
        "attempts": nonce,
        "difficulty": difficulty,
        "target": target,
        "elapsed": round(time.perf_counter() - start, 4),
    }


def verify_proof(self_str: str, nonce: int, difficulty: int,
                 claimed_hash: str | None = None) -> bool:
    """校验一个工作量证明是否成立（供前端 / 第三方复核）。"""
    difficulty = max(1, min(int(difficulty), MAX_DIFFICULTY))
    h = hakima(f"{self_str}|{nonce}", DEFAULT_LENGTH)
    if claimed_hash is not None and claimed_hash != h:
        return False
    return h[-difficulty:] == normalize(self_str)[-difficulty:]


# ---------------------------------------------------------------------------
# 迷你区块链 + 哈基币账本
# ---------------------------------------------------------------------------

class HakimaChain:
    """用哈基码工作量证明串起来的迷你区块链，并维护哈基币余额账本。"""

    def __init__(self, reward_base: int = REWARD_BASE,
                 difficulty: int = DEFAULT_DIFFICULTY):
        self.reward_base = reward_base
        self.difficulty = difficulty
        self.blocks: list[dict] = []
        self.balances: dict[str, int] = {}
        self.lock = threading.Lock()          # 串行化挖矿，避免并发把 CPU 打满
        self._mine_genesis()

    # -- 内部工具 ----------------------------------------------------------
    @property
    def latest_hash(self) -> str:
        return self.blocks[-1]["hash"] if self.blocks else "0" * DEFAULT_LENGTH

    def _mine_genesis(self) -> dict:
        """挖出创世区块（难度 1，很快，不计入排行榜余额）。"""
        return self._mine_block("哈基码创世区块", "创世区块", 1, credit=False)

    def _mine_block(self, message: str, miner: str, difficulty: int,
                    credit: bool = True) -> dict | None:
        with self.lock:
            prev = self.latest_hash
            self_str = f"{prev}|{message}"
            result = mine(self_str, difficulty)
            if not result["success"]:
                return None

            reward = self.reward_base * difficulty
            block = {
                "index": len(self.blocks),
                "prev_hash": prev,
                "message": message,
                "self_str": self_str,
                "nonce": result["nonce"],
                "hash": result["hash"],
                "target": result["target"],
                "difficulty": difficulty,
                "miner": miner,
                "reward": reward,
                "attempts": result["attempts"],
                "elapsed": result["elapsed"],
                "timestamp": time.time(),
            }
            self.blocks.append(block)
            if credit:
                self.balances[miner] = self.balances.get(miner, 0) + reward
            return block

    # -- 公开接口 ----------------------------------------------------------
    def mine_block(self, message: str, miner: str,
                   difficulty: int | None = None) -> dict | None:
        """供 Web 层调用：以当前（或指定）难度挖一个新区块并记账。"""
        difficulty = difficulty if difficulty is not None else self.difficulty
        return self._mine_block(message, miner, int(difficulty))

    def get_state(self) -> dict:
        """返回链上统计信息（JSON 友好）。"""
        return {
            "difficulty": self.difficulty,
            "reward_base": self.reward_base,
            "total_blocks": len(self.blocks),
            "total_mined": sum(self.balances.values()),
            "latest_hash": self.latest_hash,
            "balances": dict(sorted(self.balances.items(), key=lambda kv: -kv[1])),
            "latest_blocks": [dict(b) for b in reversed(self.blocks[-10:])],
        }


# ---------------------------------------------------------------------------
# 命令行自测 / 演示
# ---------------------------------------------------------------------------

if __name__ == "__main__":
    import sys
    try:
        # Windows 控制台默认 GBK，切换到 UTF-8 以便打印中文/emoji
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass

    print("=" * 70)
    print("哈基码 (Hakima Code) 自测")
    print("=" * 70)
    print(f"字母表 ({ALPHABET_SIZE} 字符): {HAKIMA_ALPHABET}\n")

    demo = "Hello, 哈基米! 🐶"
    h1 = hakima(demo)
    h2 = hakima("Hello, 哈基米! 🐹")   # 只改一个字符
    print(f"输入 : {demo}")
    print(f"哈基码: {h1}  (长度 {len(h1)})")
    print(f"改一个字符后的哈基码: {h2}")
    print("-> 雪崩效应：输入只差一个字符，输出完全不同 ✓\n")

    # 挖矿演示（难度 2，期望约 64^2 = 4096 次尝试）
    print("挖矿演示（难度 2）……")
    r = mine("哈基币第一笔交易", difficulty=2)
    for k, v in r.items():
        print(f"  {k}: {v}")
    print("\n校验工作量证明:", verify_proof("哈基币第一笔交易", r["nonce"], 2))
    print("=" * 70)
