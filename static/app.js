"use strict";

// ---------- 工具函数 ----------
const $ = (sel) => document.querySelector(sel);

function esc(s) {
  return String(s)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function fmtNum(n) {
  return Number(n).toLocaleString("zh-CN");
}

function hashWithHighlight(hash, tailLen) {
  if (!hash) return esc(hash || "");
  const head = esc(hash.slice(0, hash.length - tailLen));
  const tail = esc(hash.slice(hash.length - tailLen));
  return head + "<mark>" + tail + "</mark>";
}

async function api(path, options) {
  const resp = await fetch(path, options);
  const data = await resp.json().catch(() => ({}));
  if (!resp.ok && !data.success) {
    throw new Error(data.error || ("请求失败 (HTTP " + resp.status + ")"));
  }
  return data;
}

// ---------- Tab 切换 ----------
function openTab(name) {
  document.querySelectorAll(".tab").forEach((t) =>
    t.classList.toggle("active", t.dataset.tab === name)
  );
  document.querySelectorAll(".panel").forEach((p) =>
    p.classList.toggle("active", p.id === "panel-" + name)
  );
}

// ---------- 编码 ----------
async function doEncode() {
  const text = $("#encode-input").value;
  if (!text) { alert("请先输入要编码的文字"); return; }
  const length = parseInt($("#encode-length").value, 10);

  const btn = $("#encode-btn");
  btn.disabled = true; btn.textContent = "编码中…";
  try {
    const data = await api("/api/hakima", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ text, length }),
    });
    $("#encode-out").textContent = data.hash;
    $("#encode-out-len").textContent = data.hash.length;
    $("#alphabet").textContent = data.alphabet;
    $("#encode-result").hidden = false;
  } catch (e) {
    alert(e.message);
  } finally {
    btn.disabled = false; btn.textContent = "开始编码 🔒";
  }
}

async function copyEncode() {
  const text = $("#encode-out").textContent;
  if (!text) return;
  try { await navigator.clipboard.writeText(text); }
  catch (e) { /* fallback */ }
}

// ---------- 挖矿 ----------
async function doMine() {
  const miner = $("#miner-name").value.trim() || "匿名矿工";
  const message = $("#mine-message").value.trim();
  if (!message) { alert("请先输入挖矿内容"); return; }
  const difficulty = parseInt($("#mine-difficulty").value, 10);

  const btn = $("#mine-btn");
  const indicator = $("#mining-indicator");
  const result = $("#mine-result");
  btn.disabled = true; btn.textContent = "挖矿中…";
  indicator.hidden = false;
  result.hidden = true;

  try {
    const data = await api("/api/mine", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ miner, message, difficulty }),
    });
    renderMineResult(data.block);
    renderState(data.state);
  } catch (e) {
    result.hidden = false;
    result.className = "result mine-error";
    result.innerHTML = "❌ " + esc(e.message);
  } finally {
    btn.disabled = false; btn.textContent = "开始挖矿 ⛏️";
    indicator.hidden = true;
  }
}

function renderMineResult(b) {
  const d = b.difficulty;
  const result = $("#mine-result");
  result.hidden = false;
  result.className = "result mine-success";
  result.innerHTML = `
    <h4>🎉 挖矿成功！获得 ${esc(b.reward)} 🪙 哈基币</h4>
    <dl class="kv">
      <dt>区块高度</dt><dd>#${esc(b.index)}</dd>
      <dt>矿工</dt><dd>${esc(b.miner)}</dd>
      <dt>挖矿内容</dt><dd>${esc(b.message)}</dd>
      <dt>难度</dt><dd>${esc(d)} 位（尾部与自身重合）</dd>
      <dt>Nonce</dt><dd>${esc(b.nonce)}</dd>
      <dt>尝试次数</dt><dd>${fmtNum(b.attempts)} 次 · 耗时 ${esc(b.elapsed)} 秒</dd>
      <dt>哈基码</dt><dd><code>${hashWithHighlight(b.hash, d)}</code></dd>
      <dt>自身尾串(目标)</dt><dd><code>${esc(b.target)}</code></dd>
      <dt>上一区块哈希</dt><dd><code>${esc(b.prev_hash)}</code></dd>
    </dl>`;
}

// ---------- 链上状态 ----------
function renderState(s) {
  $("#s-blocks").textContent = fmtNum(s.total_blocks);
  $("#s-mined").textContent = fmtNum(s.total_mined);
  $("#s-difficulty").textContent = s.difficulty;
  $("#s-latest").textContent = s.latest_hash;
  $("#s-latest").title = s.latest_hash;

  // 排行榜
  const lb = $("#leaderboard");
  const entries = Object.entries(s.balances || {});
  if (entries.length === 0) {
    lb.innerHTML = '<li class="empty">暂无矿工，快去挖第一笔吧！</li>';
  } else {
    lb.innerHTML = entries
      .map(
        ([name, bal], i) =>
          `<li><span><span class="rank">#${i + 1}</span>${esc(name)}</span>` +
          `<span class="bal">${fmtNum(bal)} 🪙</span></li>`
      )
      .join("");
  }

  // 最新区块
  const blocks = $("#blocks");
  const list = s.latest_blocks || [];
  if (list.length === 0) {
    blocks.innerHTML = '<li class="empty">暂无区块</li>';
  } else {
    blocks.innerHTML = list
      .map(
        (b) =>
          `<li>
            <div class="b-top">
              <span class="b-idx">#${b.index} · ${esc(b.miner)}</span>
              <span>${esc(b.message)}</span>
            </div>
            <code>${hashWithHighlight(b.hash, b.difficulty)}</code>
            <div>nonce=${esc(b.nonce)} · 难度 ${esc(b.difficulty)} · ${fmtNum(b.attempts)} 次</div>
          </li>`
      )
      .join("");
  }
}

async function loadState() {
  try { renderState(await api("/api/state")); }
  catch (e) { /* 首次加载失败静默处理 */ }
}

async function resetChain() {
  if (!confirm("确定要重置整条区块链吗？所有余额和区块将被清空。")) return;
  try {
    const data = await api("/api/reset", { method: "POST" });
    renderState(data.state);
    $("#mine-result").hidden = true;
  } catch (e) {
    alert(e.message);
  }
}

// ---------- 初始化 ----------
document.querySelectorAll(".tab").forEach((t) =>
  t.addEventListener("click", () => openTab(t.dataset.tab))
);
$("#encode-btn").addEventListener("click", doEncode);
$("#copy-encode").addEventListener("click", copyEncode);
$("#mine-btn").addEventListener("click", doMine);
$("#reset-btn").addEventListener("click", resetChain);

loadState();
setInterval(loadState, 15000); // 每 15 秒刷新链上状态
