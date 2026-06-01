/* ============================================================
   局域精准信息整合与传达平台 — 交互逻辑（零依赖 vanilla JS）
   ============================================================ */
const D = window.__DATA__;
/* URGENCY / AUTH_LADDER / FEED 已由 data.js 声明为全局，直接复用，避免重复声明冲突 */
const { CURRENT_STUDENT: ME, CURRENT_PUBLISHER: PUB } = D;

let state = {
  side: "student",            // student | publisher
  nav: "all",                 // all | 活动 | 竞赛 | teach | course:math ...
  bannerDismissed: false,
  reviews: D.REVIEW_QUEUE.map(r => ({ ...r })),  // 可变副本
};

/* —— 标签精准匹配：一条信息是否应触达当前学生 —— */
function matches(item) {
  const t = item.target, g = ME.tags;
  if (t.school && t.school !== g.school) return false;
  if (t.college && t.college !== g.college) return false;
  if (t.class && t.class !== g.class) return false;
  if (t.league && !g.league) return false;   // 仅团员
  if (t.party && !g.party) return false;      // 仅入党积极分子
  return true;
}
// 当前学生可见的全部信息（已按标签精准过滤）
const VISIBLE = FEED.filter(matches);

/* —— 栏目定义 —— */
function navGroups() {
  const courseChildren = ME.courses.map(c => ({
    key: "course:" + c.id, label: c.subject, sub: c.teacher + " 老师", ico: "▸", course: c.id,
  }));
  return [
    { type: "item", key: "all",   label: "全部",   ico: "≣" },
    { type: "item", key: "活动",   label: "活动栏", ico: "◆" },
    { type: "item", key: "竞赛",   label: "竞赛栏", ico: "◇" },
    { type: "parent", key: "teach", label: "教学栏目", ico: "▣", children: courseChildren },
  ];
}

/* —— 计数（仅统计可见 + 重要以上的作为角标）—— */
function countFor(nav) {
  return VISIBLE.filter(it => inNav(it, nav)).length;
}
function alertCountFor(nav) {
  return VISIBLE.filter(it => inNav(it, nav) && URGENCY[it.urgency].rank >= 1).length;
}
function inNav(it, nav) {
  if (nav === "all") return true;
  if (nav === "teach") return it.category === "教学";
  if (nav.startsWith("course:")) return it.category === "教学" && ("course:" + it.course) === nav;
  return it.category === nav;
}

/* ===================== 渲染：学生端 ===================== */
function renderStudent() {
  const g = ME.tags;
  const polTags = [
    g.league ? `<span class="tag pol">共青团员</span>` : "",
    g.party  ? `<span class="tag pol">入党积极分子</span>` : "",
  ].join("");

  const groups = navGroups();
  const navHtml = groups.map(grp => {
    if (grp.type === "item") {
      return navBtn(grp);
    }
    // parent: 教学栏目 + 子科目
    const childHtml = grp.children.map(ch => {
      const active = state.nav === ch.key ? "active" : "";
      const n = countFor(ch.key);
      return `<button class="navitem child ${active}" onclick="go('${ch.key}')">
        <span class="ico">${ch.ico}</span>
        <span class="lbl">${ch.label}<br><span style="font-size:10px;color:var(--ink-3);font-weight:400">${ch.sub}</span></span>
        ${badge(ch.key, n)}
      </button>`;
    }).join("");
    return navBtn(grp) + childHtml;
  }).join("");

  const app = document.getElementById("app");
  app.innerHTML = `
    <aside class="sidebar">
      <div class="idcard">
        <div class="who"><span class="n">${ME.name}</span><span class="sid">学号 ${ME.studentId}</span></div>
        <div class="verified">● 实名已认证 · 身份可追溯</div>
        <div class="tags">
          <span class="tag">${g.school}</span>
          <span class="tag">${g.college}</span>
          <span class="tag">${g.class}</span>
          ${polTags}
        </div>
        <div class="lock-note"><span class="lock"></span> 身份标签为硬性属性，本人不可自主修改</div>
      </div>
      <div class="side-sec">
        <div class="h">栏目 · 按需直达</div>
        ${navHtml}
      </div>
    </aside>
    <main class="main">
      <div id="banner-slot"></div>
      <div class="main-inner" id="feed-slot"></div>
    </main>
  `;
  renderBanner();
  renderFeed();
}

function navBtn(grp) {
  const active = state.nav === grp.key ? "active" : "";
  const n = countFor(grp.key);
  return `<button class="navitem ${active}" onclick="go('${grp.key}')">
    <span class="ico">${grp.ico}</span><span class="lbl">${grp.label}</span>${badge(grp.key, n)}
  </button>`;
}
function badge(navKey, n) {
  if (!n) return "";
  const alert = alertCountFor(navKey) > 0 ? "alert" : "";
  return `<span class="badge ${alert}">${n}</span>`;
}

/* 紧急横幅：仅当存在「紧急」级别且未被消除时出现，体现“非必要不打扰” */
function renderBanner() {
  const slot = document.getElementById("banner-slot");
  if (!slot) return;
  const urgent = VISIBLE.filter(it => it.urgency === "urgent");
  if (!urgent.length || state.bannerDismissed) { slot.innerHTML = ""; return; }
  const it = urgent[0];
  slot.innerHTML = `
    <div class="urgent-banner">
      <span class="tagword">紧急</span>
      <span class="txt">${urgent.length} 条紧急事项需你处理：<b>${it.title}</b></span>
      <button onclick="openItem('${it.id}')">查看</button>
      <button onclick="dismissBanner()" style="background:transparent;color:#fff;border:1px solid #fff8">知道了</button>
    </div>`;
}
function dismissBanner() { state.bannerDismissed = true; renderBanner(); }

function renderFeed() {
  const slot = document.getElementById("feed-slot");
  if (!slot) return;
  const items = VISIBLE.filter(it => inNav(it, state.nav))
    .sort((a, b) => URGENCY[b.urgency].rank - URGENCY[a.urgency].rank);

  slot.innerHTML = sectionHead() + (
    items.length
      ? `<div class="list">${items.map(cardHtml).join("")}</div>`
      : `<div class="empty"><div class="big">这里现在没有需要你关注的信息</div>看完即走，不必停留。</div>`
  );
}

function sectionHead() {
  const map = {
    all:  ["全部信息", "所有面向你开放的事务信息，按紧急度排序。聊天归聊天，事务归事务。"],
    活动: ["活动栏", "面向你开放的校内活动。仅显示与你标签匹配的内容，无关活动不会出现。"],
    竞赛: ["竞赛栏", "学科竞赛、文体赛事的报名与赛程信息。"],
    teach:["教学栏目", "按你的实际授课科目分设老师专属子栏，只承载与你直接相关的课业。"],
  };
  let title, desc, crumb = "栏目";
  if (state.nav.startsWith("course:")) {
    const c = ME.courses.find(x => ("course:" + x.id) === state.nav);
    title = c.subject; desc = `${c.teacher} 老师发布的作业与课程任务，仅你所在班级可见。`; crumb = "教学栏目";
  } else {
    [title, desc] = map[state.nav] || map.all;
  }
  return `<div class="section-head">
    <div class="crumb">${crumb}</div><h1>${title}</h1><div class="desc">${desc}</div>
  </div>`;
}

function cardHtml(it) {
  const u = URGENCY[it.urgency];
  return `<article class="card" onclick="openItem('${it.id}')">
    <div class="row1">
      <span class="u-dot ${it.urgency}"></span>
      <span class="u-pill ${it.urgency}">${u.label}</span>
      <span class="cat-pill">${it.category}</span>
      <span class="when">${it.postedAt}</span>
    </div>
    <h3>${it.title}</h3>
    <div class="meta">
      <span><span class="k">发布</span> ${it.publisher}</span>
      <span><span class="k">时间</span> ${it.period}</span>
    </div>
    <span class="target-chip">精准送达 · ${it.targetDesc}</span>
  </article>`;
}

/* ===================== 详情抽屉 + AI 总结 ===================== */
function openItem(id) {
  const it = FEED.find(x => x.id === id);
  if (!it) return;
  const u = URGENCY[it.urgency];
  const atts = it.attachments.length
    ? `<div class="atts"><div class="h">官方附件</div>${it.attachments.map(a =>
        `<div class="att"><span class="ico">▤</span> ${a} <span class="sz">点击下载</span></div>`).join("")}</div>`
    : "";

  document.getElementById("drawer").innerHTML = `
    <div class="dhead">
      <div style="flex:1">
        <div class="row1">
          <span class="u-pill ${it.urgency}">${u.label}</span>
          <span class="cat-pill">${it.category}</span>
        </div>
        <h2>${it.title}</h2>
      </div>
      <button class="x" onclick="closeDrawer()">×</button>
    </div>
    <div class="dbody">
      <div class="dmeta">
        <span class="k">发布人</span><span class="v">${it.publisher} · 实名</span>
        <span class="k">送达对象</span><span class="v">${it.targetDesc}</span>
        <span class="k">时间范围</span><span class="v">${it.period}</span>
        <span class="k">打扰力度</span><span class="v">${u.reach}</span>
      </div>

      <div class="ai">
        <div class="ai-head"><span class="spark">✦</span> AI 一键总结 · 不必逐字阅读</div>
        <div class="ai-body muted" id="ai-body">点击下方按钮，让 AI 提炼这条信息的核心要点。</div>
        <button class="ai-go" id="ai-go" onclick="runAI('${it.id}')">生成摘要</button>
      </div>

      <div class="body-text">${it.body}</div>
      ${atts}
    </div>`;
  document.getElementById("scrim").classList.add("open");
  document.getElementById("drawer").classList.add("open");
  document.getElementById("drawer").setAttribute("aria-hidden", "false");
}
function closeDrawer() {
  document.getElementById("scrim").classList.remove("open");
  document.getElementById("drawer").classList.remove("open");
}
/* 模拟 AI 接口：逐字打出预置摘要（真实环境对接 AI API）*/
function runAI(id) {
  const it = FEED.find(x => x.id === id);
  const body = document.getElementById("ai-body");
  const go = document.getElementById("ai-go");
  if (!it || !body) return;
  go.disabled = true; go.textContent = "AI 正在阅读全文…";
  body.classList.remove("muted"); body.textContent = "";
  const text = it.aiSummary; let i = 0;
  const timer = setInterval(() => {
    body.textContent = text.slice(0, ++i);
    if (i >= text.length) { clearInterval(timer); go.textContent = "已总结"; }
  }, 22);
}

/* ===================== 渲染：发布端 ===================== */
let form = { category: "", urgency: "", targets: [] };

function renderPublisher() {
  form = { category: "", urgency: "", targets: [] };
  const ladder = AUTH_LADDER.map(r => {
    const me = r.level === PUB.level ? "me" : "";
    const you = r.level === PUB.level ? `<span class="you">← 你在这一级</span>` : "";
    return `<div class="rung ${me}">
      <div class="lv">${r.level}</div>
      <div><div class="role">${r.role}${you}</div>
      <div class="meta">范围：${r.scope}　·　${r.grant}</div></div>
    </div>`;
  }).join("");

  const pending = state.reviews.filter(r => r.status === "pending").length;

  document.getElementById("app").innerHTML = `
    <div class="pub-wrap">
      <div class="pub-left">
        <div class="panel">
          <div class="ph">当前发布者 · 实名</div>
          <div class="who" style="display:flex;align-items:baseline;gap:10px">
            <span style="font-size:20px;font-weight:700">${PUB.name}</span>
            <span style="font-size:12px;color:var(--ink-2)">${PUB.title}</span>
          </div>
          <div class="verified" style="margin-top:6px">● 实名已认证　·　由 ${PUB.grantedBy} 分封</div>
          <div style="margin-top:12px;font-size:12px;color:var(--ink-2)">
            你的发布范围被严格限定为：
            <span style="display:inline-flex;gap:6px;flex-wrap:wrap;margin-top:6px">
              ${PUB.scope.map(s => `<span class="tag">${s}</span>`).join("")}
            </span>
          </div>
        </div>

        <div class="panel">
          <div class="ph">标准化发布 · 四步必填</div>
          ${formHtml()}
        </div>
      </div>

      <aside class="pub-right">
        <div class="panel">
          <div class="ph">自上而下 · 分封权限阶梯</div>
          <div class="ladder">${ladder}</div>
          <div class="flow-note"><span class="lock"></span> 不可越级、不可超范围；下级权限需上级审核生效。</div>
        </div>
        <div class="panel">
          <div class="ph">待我审核 · ${pending} 条</div>
          <div id="review-slot">${reviewListHtml()}</div>
        </div>
      </aside>
    </div>
  `;
  bindFormReactivity();
}

function formHtml() {
  const cats = ["教务通知", "活动", "竞赛"];
  return `
    <div class="field">
      <label>① 信息分类<span class="req">*</span><span class="hint">决定进入学生端哪个栏目</span></label>
      <div class="chips" id="cat-chips">
        ${cats.map(c => {
          const allow = PUB.canPublishCategories.includes(c === "教务通知" ? "教务通知" : c);
          return `<button class="chip-btn" data-cat="${c}" ${allow ? "" : "disabled title='超出你的权限范围'"}>${c}</button>`;
        }).join("")}
      </div>
    </div>

    <div class="field">
      <label>② 时间范围<span class="req">*</span><span class="hint">有效周期 / 起止时间</span></label>
      <input class="in" id="f-period" placeholder="如：2026-06-07 23:59 截止" />
    </div>

    <div class="field">
      <label>③ 信息名称<span class="req">*</span><span class="hint">精简标题</span></label>
      <input class="in" id="f-title" placeholder="如：第13周作业 · 实现线段树" />
    </div>

    <div class="field">
      <label>④ 正文详情 + 附件<span class="req">*</span></label>
      <textarea class="in" id="f-body" placeholder="填写正文，可上传官方配套资料、附件文件…"></textarea>
      <div style="display:flex;gap:8px;margin-top:8px">
        <button class="btn-ghost" type="button" onclick="alert('原型演示：此处接入文件选择')">＋ 添加附件</button>
      </div>
    </div>

    <div class="field">
      <label>送达对象 · 标签精准圈选<span class="req">*</span></label>
      <div class="chips" id="tgt-chips">
        ${PUB.scope.map(s => `<button class="chip-btn" data-tgt="${s}">${s}</button>`).join("")}
      </div>
    </div>

    <div class="field">
      <label>紧急程度<span class="req">*</span><span class="hint">平台据此匹配打扰力度 · 非必要不打扰</span></label>
      <div class="chips" id="u-chips">
        ${Object.values(URGENCY).map(u =>
          `<button class="chip-btn" data-u="${u.key}">${u.label}</button>`).join("")}
      </div>
      <div id="reach-slot"></div>
    </div>

    <div class="field" id="estimate-slot"></div>

    <div class="submit-row">
      <button class="btn-primary" onclick="submitPost()">提交（需上级审核后生效）</button>
      <button class="btn-ghost" onclick="renderPublisher()">重置</button>
    </div>
    <div class="flow-note">
      <span>⓵</span> 未经审核的内容一律无法对外发布、无法触达任何用户；所有发布实名可追溯。
    </div>
  `;
}

function bindFormReactivity() {
  const wire = (sel, attr, cb) => document.querySelectorAll(sel).forEach(b => {
    if (b.disabled) return;
    b.onclick = () => cb(b, b.getAttribute(attr));
  });
  wire("#cat-chips .chip-btn", "data-cat", (b, v) => {
    document.querySelectorAll("#cat-chips .chip-btn").forEach(x => x.classList.remove("on"));
    b.classList.add("on"); form.category = v;
  });
  wire("#tgt-chips .chip-btn", "data-tgt", (b, v) => {
    b.classList.toggle("on");
    form.targets = [...document.querySelectorAll("#tgt-chips .chip-btn.on")].map(x => x.getAttribute("data-tgt"));
    updateEstimate();
  });
  wire("#u-chips .chip-btn", "data-u", (b, v) => {
    document.querySelectorAll("#u-chips .chip-btn").forEach(x => { x.className = "chip-btn"; });
    b.classList.add("on", "u-on-" + v); form.urgency = v;
    updateReach();
  });
}

function updateReach() {
  const slot = document.getElementById("reach-slot");
  if (!slot || !form.urgency) { if (slot) slot.innerHTML = ""; return; }
  const u = URGENCY[form.urgency];
  slot.innerHTML = `<div class="reach-note ${form.urgency}">
    <span>◉</span><span><b>${u.label}</b> · 触达方式：${u.reach}</span></div>`;
}
function updateEstimate() {
  const slot = document.getElementById("estimate-slot");
  if (!slot) return;
  // 粗略估算覆盖人数（演示用）：每班约 32 人
  const n = form.targets.length * 32;
  slot.innerHTML = form.targets.length
    ? `<div class="estimate">预计精准送达 <b>${n}</b> 人　·　仅标签匹配者可见，无关人群零打扰</div>` : "";
}

function submitPost() {
  const title = (document.getElementById("f-title")?.value || "").trim();
  const period = (document.getElementById("f-period")?.value || "").trim();
  const body = (document.getElementById("f-body")?.value || "").trim();
  const miss = [];
  if (!form.category) miss.push("信息分类");
  if (!period) miss.push("时间范围");
  if (!title) miss.push("信息名称");
  if (!body) miss.push("正文详情");
  if (!form.targets.length) miss.push("送达对象");
  if (!form.urgency) miss.push("紧急程度");
  if (miss.length) { alert("请先完成必填项：\n· " + miss.join("\n· ")); return; }

  alert(
    "✓ 已提交，进入审核流程\n\n" +
    `分类：${form.category}\n` +
    `标题：${title}\n` +
    `送达：${form.targets.join("、")}（标签精准）\n` +
    `紧急度：${URGENCY[form.urgency].label} → ${URGENCY[form.urgency].reach}\n\n` +
    "状态：待上级审核。未经审核不会触达任何用户。"
  );
  renderPublisher();
}

/* 审核队列操作 */
function reviewListHtml() {
  return state.reviews.map(r => {
    if (r.status === "pending") {
      return `<div class="rev">
        <div class="rtop"><span class="u-pill ${r.urgency}">${URGENCY[r.urgency].label}</span><span class="cat-pill">${r.category}</span></div>
        <h4>${r.title}</h4>
        <div class="rby">提交：${r.submittedBy}　·　目标：${r.target}</div>
        <div class="rbody">${r.body}</div>
        <div class="racts">
          <button class="ok" onclick="review('${r.id}','approved')">通过</button>
          <button class="no" onclick="review('${r.id}','rejected')">退回</button>
        </div>
      </div>`;
    }
    return `<div class="rev done">
      <h4>${r.title}</h4>
      <div class="rby">提交：${r.submittedBy}</div>
      <div class="stamp ${r.status}">${r.status === "approved" ? "已通过 · 已对目标人群生效" : "已退回 · 未触达任何用户"}</div>
    </div>`;
  }).join("");
}
function review(id, status) {
  const r = state.reviews.find(x => x.id === id);
  if (r) r.status = status;
  document.getElementById("review-slot").innerHTML = reviewListHtml();
  // 更新标题计数
  const pending = state.reviews.filter(x => x.status === "pending").length;
  const ph = [...document.querySelectorAll(".pub-right .ph")].find(e => e.textContent.includes("待我审核"));
  if (ph) ph.textContent = `待我审核 · ${pending} 条`;
}

/* ===================== 导航 / 切换 ===================== */
function go(navKey) { state.nav = navKey; renderStudent(); }
function switchSide(side) {
  state.side = side;
  document.getElementById("btn-student").classList.toggle("active", side === "student");
  document.getElementById("btn-publisher").classList.toggle("active", side === "publisher");
  closeDrawer();
  side === "student" ? renderStudent() : renderPublisher();
}

document.addEventListener("keydown", e => { if (e.key === "Escape") closeDrawer(); });

/* 启动 */
renderStudent();
