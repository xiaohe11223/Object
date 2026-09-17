# 🐶 哈基码 · 哈基币挖矿平台

一个用于学习「哈希函数 + 工作量证明（PoW）+ 区块链」的迷你项目。

- **哈基码**：使用 **64 字符字母表** 的单向编码函数（类似哈希），把任意文字变成固定长度、不可逆的密文串，且具备雪崩效应。
- **挖矿**：参考比特币挖矿，寻找 `nonce` 使 `哈基码(内容 + "|" + nonce)` 的**末尾若干位**与「自身」内容的末尾若干位**重合**，成功即发放哈基币。
- **Web 平台**：Flask 后端 + 原生 HTML/CSS/JS 前端，支持编码、挖矿、账本查看。

> ⚠️ 仅用于学习 / 娱乐。哈基码不是安全哈希，哈基币不是真正的加密货币，请勿用于生产环境。

## 项目结构

```
HJM/
├── hakima.py              # 核心：哈基码函数、工作量证明、迷你区块链
├── app.py                 # Flask 后端（API，需 pip install flask）
├── serve.py               # 零依赖后端（仅标准库，无需安装任何东西）
├── requirements.txt
├── README.md
├── templates/
│   └── index.html         # 网页
└── static/
    ├── style.css          # 样式
    └── app.js             # 前端逻辑
```

## 快速开始

**方式 A：零依赖（推荐，仅需 Python）**

```bash
python serve.py
```

**方式 B：使用 Flask**

```bash
pip install -r requirements.txt   # 只需 Flask，核心算法只用标准库
python app.py
```

浏览器打开 **http://127.0.0.1:5000**

> 两种方式接口完全一致。端口可通过环境变量修改：`PORT=8080 python serve.py`（Windows: `$env:PORT=8080; python serve.py`）

## 哈基码函数（核心算法）

```python
from hakima import hakima, mine, verify_proof

# 编码：任意文字 -> 64 字符哈基码
code = hakima("Hello, 哈基米！🐶", length=64)

# 挖矿：找到 nonce 使哈基码尾部 difficulty 位与 normalize(自身) 尾部重合
result = mine("哈基币第一笔交易", difficulty=2)
print(result["nonce"], result["hash"], result["target"], result["attempts"])

# 校验
print(verify_proof("哈基币第一笔交易", result["nonce"], 2))
```

### 算法说明

1. **字母表**：`ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_`（64 字符，URL 安全，可自行替换）。
2. **哈基码**：`sha256(输入)` 作为种子，再派生若干 `sha256(seed || counter)` 块，拼成 URL-safe Base64 后取前 `length` 个字符。确定性、单向、雪崩效应。
3. **挖矿目标**：`target = normalize(自身)[-difficulty:]`。`normalize` 把字母表外的字符（中文、emoji 等）用 SHA-256 映射回字母表，保证任意语言都能挖矿。
4. **难度**：每 +1，期望尝试次数 ×64（难度 1≈64 次，2≈4096，3≈26 万，4≈1678 万）。
5. **奖励**：`10 × 难度` 哈基币。
6. **区块链**：每个新区块记录上一区块哈希（`self_str = 上一哈希 | 内容`），形成不可篡改的链。

## API

| 方法 | 路径            | 说明                                        |
| ---- | --------------- | ------------------------------------------- |
| GET  | `/`             | 网页端挖矿平台                              |
| POST | `/api/hakima`   | `{text, length}` → `{hash, alphabet, ...}`  |
| POST | `/api/mine`     | `{miner, message, difficulty}` → 新区块+账本 |
| GET  | `/api/state`    | 区块高度、总挖矿量、难度、排行榜、最新区块   |
| POST | `/api/reset`    | 重置整条链（演示用）                        |

## 单独测试核心模块

```bash
python hakima.py
```

会打印字母表、雪崩效应演示、一次难度 2 的挖矿结果与校验。

## 概念对应

| 本项目 | 比特币 |
| ------ | ------ |
| 哈基码（64 字符，单向） | SHA-256 |
| 尾部与自身重合 | 哈希以若干 0 开头 |
| nonce 穷举 | nonce 穷举 |
| 难度 | 目标难度（target） |
| 哈基币奖励 | 区块奖励 |
| 上一区块哈希链 | 区块链 |
