/* ============================================================
   连真实后端的前端 —— REST API + JWT 鉴权（登录页 / 账号菜单 / 改密）。
   ============================================================ */
const API = 'http://localhost:8080/api/v1';
const TOKEN_KEY = 'ntk_token';
let state = { token: localStorage.getItem(TOKEN_KEY), side: 'student', nav: 'all', me: null };

async function api(path, opts = {}) {
  const headers = { 'Content-Type': 'application/json', ...(opts.headers || {}) };
  if (state.token) headers['Authorization'] = 'Bearer ' + state.token;
  const res = await fetch(API + path, { ...opts, headers });
  if (res.status === 401) {                 // 令牌缺失/过期：清除并回登录页
    setToken(null);
    if (!path.startsWith('/auth/')) showLogin('登录已过期，请重新登录');
    throw new Error('未认证');
  }
  if (!res.ok) {
    let msg = res.status;
    try { msg = (await res.json()).message || msg; } catch {}
    throw new Error(msg);
  }
  const txt = await res.text();
  return txt ? JSON.parse(txt) : null;
}

function setToken(t) {
  state.token = t;
  if (t) localStorage.setItem(TOKEN_KEY, t); else localStorage.removeItem(TOKEN_KEY);
}

/* 学号/工号 + 口令 换取 JWT */
async function doLogin(userNo, password) {
  const res = await api('/auth/login', { method: 'POST', body: JSON.stringify({ userNo, password }) });
  setToken(res.token);
}

function logout() {
  setToken(null);
  state.me = null; state.nav = 'all'; state.side = 'student';
  showLogin();
}

const U_LABEL = { NORMAL: '普通', IMPORTANT: '重要', URGENT: '紧急' };
const esc = s => (s == null ? '' : String(s).replace(/[&<>]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;' }[c])));

/* 页面内轻提示，替代原生 alert */
function toast(text, kind = 'info') {
  let wrap = document.getElementById('toast-wrap');
  if (!wrap) { wrap = document.createElement('div'); wrap.id = 'toast-wrap'; wrap.className = 'toast-wrap'; document.body.appendChild(wrap); }
  const t = document.createElement('div');
  t.className = `toast ${kind}`;
  t.innerHTML = `<span class="dot"></span><span>${esc(text)}</span>`;
  wrap.appendChild(t);
  setTimeout(() => { t.classList.add('out'); setTimeout(() => t.remove(), 240); }, 2600);
}
const SPINNER = '<div class="loading"><span class="spinner"></span>加载中…</div>';

/* ===================== 登录页 ===================== */
const DEMO_ACCTS = [
  ['2023110258', '林知微·学生'], ['2023110201', '高远·班长'],
  ['T0002', '陈明·老师'], ['T0001', '周维·院长'], ['P0001', '赵正华·校长'],
];

function showLogin(msg) {
  document.getElementById('topbar').hidden = true;
  document.getElementById('app').hidden = true;
  closeDrawer();
  const el = document.getElementById('login');
  el.hidden = false;
  el.innerHTML = `
    <form class="login-card" onsubmit="submitLogin(event)">
      <div class="login-brand"><div class="logo">枢</div>
        <div><div class="t1">校内信息中枢</div><div class="t2">精准 · 干净 · 不打扰</div></div></div>
      <h2>登录</h2>
      <div class="lead">用学号 / 工号与口令登录</div>
      <div class="login-err" id="login-err" ${msg ? '' : 'hidden'}>
        <span class="dot" style="width:7px;height:7px;border-radius:999px;background:#ff3d7f;flex:0 0 7px"></span>
        <span>${esc(msg || '')}</span></div>
      <div class="field"><label>学号 / 工号</label>
        <input class="in" id="li-userno" autocomplete="username" placeholder="如 2023110258" /></div>
      <div class="field"><label>口令</label>
        <input class="in" id="li-pw" type="password" autocomplete="current-password" placeholder="口令" /></div>
      <button class="btn-primary" type="submit">登录</button>
      <div class="login-hint">演示账号（口令均为 <b>campus123</b>，点击自动填入）：<br>
        ${DEMO_ACCTS.map(([no, label]) => `<span class="acct" onclick="fillLogin('${no}')">${label}</span>`).join(' · ')}
      </div>
    </form>`;
  const u = document.getElementById('li-userno'); if (u) u.focus();
}

function fillLogin(no) {
  document.getElementById('li-userno').value = no;
  document.getElementById('li-pw').value = 'campus123';
  document.getElementById('li-pw').focus();
}

async function submitLogin(e) {
  e.preventDefault();
  const userNo = document.getElementById('li-userno').value.trim();
  const pw = document.getElementById('li-pw').value;
  if (!userNo || !pw) { showLoginErr('请输入学号/工号与口令'); return; }
  const btn = e.target.querySelector('button[type=submit]');
  btn.disabled = true; btn.textContent = '登录中…';
  try {
    await doLogin(userNo, pw);
    showApp(); state.nav = 'all'; state.side = 'student';
    document.getElementById('btn-student').classList.add('active');
    document.getElementById('btn-publisher').classList.remove('active');
    render();
  } catch (e2) {
    showLoginErr(e2.message === '未认证' ? '账号或口令不正确' : e2.message);
    btn.disabled = false; btn.textContent = '登录';
  }
}

function showLoginErr(m) {
  const el = document.getElementById('login-err'); if (!el) return;
  el.hidden = false; el.querySelector('span:last-child').textContent = m;
}

function showApp() {
  document.getElementById('login').hidden = true;
  document.getElementById('topbar').hidden = false;
  document.getElementById('app').hidden = false;
}

/* ===================== 顶栏账号菜单 ===================== */
function renderAccount() {
  const me = state.me; if (!me) return;
  document.getElementById('account').innerHTML = `
    <button class="acct-btn" onclick="toggleAcctMenu(event)" aria-haspopup="true">
      <span class="acct-avatar">${esc((me.realName || '?').slice(0, 1))}</span>
      <span class="acct-name">${esc(me.realName)}</span><span class="acct-chev">▾</span>
    </button>
    <div class="acct-menu" id="acct-menu" hidden>
      <div class="acct-who"><div class="n">${esc(me.realName)}</div><div class="no">${esc(me.userNo || '')}</div></div>
      <button onclick="openChangePassword()">修改口令</button>
      <button class="danger" onclick="logout()">退出登录</button>
    </div>`;
}
function toggleAcctMenu(e) { e.stopPropagation(); const m = document.getElementById('acct-menu'); if (m) m.hidden = !m.hidden; }
document.addEventListener('click', () => { const m = document.getElementById('acct-menu'); if (m) m.hidden = true; });

/* ===================== 通用模态框 + 修改口令 ===================== */
const val = id => (document.getElementById(id)?.value || '');

function openModal(title, bodyHtml) {
  let host = document.getElementById('modal-host');
  if (!host) { host = document.createElement('div'); host.id = 'modal-host'; document.body.appendChild(host); }
  host.innerHTML = `
    <div class="modal-scrim" id="modal-scrim" onclick="if(event.target.id==='modal-scrim')closeModal()">
      <div class="modal-card" role="dialog" aria-modal="true">
        <div class="modal-head"><h3>${esc(title)}</h3><button class="x" onclick="closeModal()" aria-label="关闭">×</button></div>
        <div class="modal-body">${bodyHtml}</div>
      </div></div>`;
  requestAnimationFrame(() => document.getElementById('modal-scrim').classList.add('open'));
}
function closeModal() {
  const s = document.getElementById('modal-scrim'); if (!s) return;
  s.classList.remove('open');
  setTimeout(() => { const h = document.getElementById('modal-host'); if (h) h.innerHTML = ''; }, 200);
}

function openChangePassword() {
  openModal('修改口令', `
    <form onsubmit="submitChangePassword(event)">
      <div class="form-err" id="cp-err"></div>
      <div class="field"><label>原口令</label>
        <input class="in" id="cp-old" type="password" autocomplete="current-password" /></div>
      <div class="field"><label>新口令（至少 6 位）</label>
        <input class="in" id="cp-new" type="password" autocomplete="new-password" /></div>
      <div class="field"><label>确认新口令</label>
        <input class="in" id="cp-new2" type="password" autocomplete="new-password" /></div>
      <button class="btn-primary" type="submit">确认修改</button>
    </form>`);
  setTimeout(() => { const i = document.getElementById('cp-old'); if (i) i.focus(); }, 60);
}
async function submitChangePassword(e) {
  e.preventDefault();
  const oldp = val('cp-old'), n1 = val('cp-new'), n2 = val('cp-new2');
  const errEl = document.getElementById('cp-err');
  if (n1.length < 6) { errEl.textContent = '新口令至少 6 位'; return; }
  if (n1 !== n2) { errEl.textContent = '两次输入的新口令不一致'; return; }
  const btn = e.target.querySelector('button[type=submit]');
  btn.disabled = true; btn.textContent = '提交中…';
  try {
    await api('/auth/change-password', { method: 'POST', body: JSON.stringify({ oldPassword: oldp, newPassword: n1 }) });
    closeModal(); toast('口令已修改', 'ok');
  } catch (e2) {
    errEl.textContent = e2.message; btn.disabled = false; btn.textContent = '确认修改';
  }
}

function switchSide(side) {
  state.side = side;
  document.getElementById('btn-student').classList.toggle('active', side === 'student');
  document.getElementById('btn-publisher').classList.toggle('active', side === 'publisher');
  closeDrawer();
  render();
}

async function render() {
  document.getElementById('app').innerHTML = SPINNER;
  try {
    state.me = await api('/me');
  } catch (e) { if (e.message !== '未认证') document.getElementById('app').innerHTML = err(e); return; }
  renderAccount();
  if (state.side === 'student') renderStudent(); else renderPublisher();
}

function err(e) { return `<div class="empty" style="padding:60px"><div class="big">无法连接后端</div>${esc(e.message)}<br><br>请确认应用已在 localhost:8080 运行。</div>`; }

/* ===================== 学生端 ===================== */
async function renderStudent() {
  const me = state.me;
  const polTags = (me.tags || []).filter(t => t === 'LEAGUE_MEMBER' || t === 'PARTY_ACTIVIST')
    .map(t => `<span class="tag pol">${t === 'LEAGUE_MEMBER' ? '共青团员' : '入党积极分子'}</span>`).join('');
  const courses = me.courses || [];
  const teachNav = courses.map(c =>
    `<button class="navitem child" onclick="go('course:${c.teacherId}:${esc(c.subject)}')">
       <span class="ico">▸</span><span class="lbl">${esc(c.subject)}</span></button>`).join('');

  document.getElementById('app').innerHTML = `
    <aside class="sidebar">
      <div class="idcard">
        <div class="who"><span class="n">${esc(me.realName)}</span><span class="sid">${esc(me.userNo)}</span></div>
        <div class="verified">● 实名已认证 · 身份可追溯</div>
        <div class="tags">
          <span class="tag">学校#${me.schoolId}</span><span class="tag">学院#${me.collegeId}</span>
          <span class="tag">班级#${me.classId}</span>${polTags}
        </div>
        <div class="lock-note"><span class="lock"></span> 身份标签硬性属性，本人不可修改</div>
      </div>
      <div class="side-sec">
        <div class="h">栏目 · 按需直达</div>
        ${navBtn('all', '≣', '全部')}${navBtn('活动', '◆', '活动栏')}${navBtn('竞赛', '◇', '竞赛栏')}
        <button class="navitem ${state.nav === 'teach' ? 'active' : ''}" onclick="go('teach')"><span class="ico">▣</span><span class="lbl">教学栏目</span></button>
        ${teachNav}
      </div>
      <div class="side-sec">
        <div class="h">召回</div>
        <div style="padding:0 16px"><input id="q" class="in" placeholder="搜索…" onkeydown="if(event.key==='Enter')doSearch()" style="font-size:13px"/></div>
      </div>
    </aside>
    <main class="main">
      <nav class="mobile-nav">
        ${mNav('all', '全部')}${mNav('活动', '活动栏')}${mNav('竞赛', '竞赛栏')}${mNav('teach', '教学栏目')}
      </nav>
      <div id="banner"></div>
      <div class="main-inner" id="feed"></div>
    </main>`;
  loadAlerts();
  loadFeed();
}

function mNav(key, lbl) {
  const on = state.nav === key || (key === 'teach' && state.nav.startsWith('course:'));
  return `<button class="${on ? 'active' : ''}" onclick="go('${key}')">${lbl}</button>`;
}

function navBtn(key, ico, lbl) {
  return `<button class="navitem ${state.nav === key ? 'active' : ''}" onclick="go('${key}')"><span class="ico">${ico}</span><span class="lbl">${lbl}</span></button>`;
}
function go(nav) { state.nav = nav; renderStudent(); }

async function loadAlerts() {
  const slot = document.getElementById('banner'); if (!slot) return;
  try {
    const alerts = await api('/alerts');
    const urgent = alerts.filter(a => a.kind === 'URGENT_BANNER');
    if (!urgent.length) { slot.innerHTML = ''; return; }
    const a = urgent[0];
    slot.innerHTML = `<div class="urgent-banner"><span class="tagword">紧急</span>
      <span class="txt">${urgent.length} 条紧急事项：<b>${esc(a.title)}</b></span>
      <button onclick="openItem(${a.contentId})">查看</button>
      <button onclick="dismiss(${a.contentId})" style="background:transparent;color:#fff;border:1px solid #fff8">知道了</button></div>`;
  } catch {}
}
async function dismiss(id) { await api(`/alerts/${id}/dismiss`, { method: 'POST' }); loadAlerts(); }

async function loadFeed() {
  const slot = document.getElementById('feed'); if (!slot) return;
  slot.innerHTML = SPINNER;
  try {
    let items, head;
    if (state.nav === 'teach' || state.nav.startsWith('course:')) {
      const cols = await api('/feed/teaching');
      let show = cols;
      if (state.nav.startsWith('course:')) {
        const [, tid, subj] = state.nav.split(':');
        show = cols.filter(c => String(c.teacherId) === tid && c.subject === subj);
      }
      head = sectionHead('教学栏目', '按你的选课分「科目+老师」子栏，只含与你直接相关的课业。');
      slot.innerHTML = head + show.map(col =>
        `<div class="section-head" style="border-bottom:0;padding-bottom:6px"><div class="crumb">${esc(col.subject)} · ${esc(col.teacherName)} 老师</div></div>`
        + (col.items.length ? col.items.map(card).join('') : `<div class="empty">该科目暂无内容</div>`)).join('');
      return;
    }
    const cat = state.nav === 'all' ? '' : `?category=${encodeURIComponent(state.nav)}`;
    items = await api('/feed' + cat);
    const titles = { all: ['全部信息', '所有面向你开放的事务信息，按紧急度排序。'], '活动': ['活动栏', '面向你开放的校内活动。'], '竞赛': ['竞赛栏', '学科与文体竞赛报名/赛程。'] };
    const [t, d] = titles[state.nav] || titles.all;
    slot.innerHTML = sectionHead(t, d) + (items.length ? items.map(card).join('') : `<div class="empty"><div class="big">这里现在没有需要你关注的信息</div>看完即走，不必停留。</div>`);
  } catch (e) { slot.innerHTML = err(e); }
}

function sectionHead(t, d) { return `<div class="section-head"><div class="crumb">栏目</div><h1>${t}</h1><div class="desc">${d}</div></div>`; }

function card(it) {
  const u = (it.urgency || 'NORMAL').toLowerCase();
  return `<article class="card" onclick="openItem(${it.id})">
    <div class="row1"><span class="u-dot ${u}"></span><span class="u-pill ${u}">${U_LABEL[it.urgency] || '普通'}</span>
      <span class="cat-pill">${esc(it.category)}</span><span class="when">${esc((it.publishedAt || '').slice(0, 16).replace('T', ' '))}</span></div>
    <h3>${esc(it.title)}</h3>
    <div class="meta"><span><span class="k">时效</span> ${esc(it.timeAt ? it.timeAt.slice(0,16).replace('T',' ') : '—')}</span>
      <span><span class="k">回执</span> ${it.receiptLevel === 'NONE' ? '无' : it.receiptLevel}</span></div>
  </article>`;
}

async function doSearch() {
  const q = document.getElementById('q').value.trim(); if (!q) return;
  const slot = document.getElementById('feed');
  const items = await api('/search?q=' + encodeURIComponent(q));
  slot.innerHTML = sectionHead('搜索：' + esc(q), '召回工具 · 仅在你可见范围内检索。') +
    (items.length ? items.map(card).join('') : `<div class="empty">无匹配结果</div>`);
}

async function openItem(id) {
  let it;
  try { it = await api('/content/' + id); } catch { return; }
  const u = (it.urgency || 'NORMAL').toLowerCase();
  const receiptBtn = it.receiptLevel !== 'NONE'
    ? `<button class="btn-primary" style="margin-top:14px" onclick="confirmReceipt(${it.id},'${it.receiptLevel}')">确认收到（${it.receiptLevel === 'STRONG' ? '我已阅读并知悉' : '点此确认'}）</button>` : '';
  document.getElementById('drawer').innerHTML = `
    <div class="dhead"><div style="flex:1"><div class="row1"><span class="u-pill ${u}">${U_LABEL[it.urgency]}</span><span class="cat-pill">${esc(it.category)}</span></div>
      <h2>${esc(it.title)}</h2></div><button class="x" onclick="closeDrawer()">×</button></div>
    <div class="dbody">
      <div class="dmeta"><span class="k">时间范围</span><span class="v">${esc(it.timeAt ? it.timeAt.replace('T',' ').slice(0,16) : '—')}</span>
        <span class="k">紧急度</span><span class="v">${U_LABEL[it.urgency]}</span></div>
      <div class="ai"><div class="ai-head"><span class="spark">✦</span> AI 一键总结</div>
        <div class="ai-body muted" id="ai-body">点击生成，让 AI 提炼要点。</div>
        <button class="ai-go" id="ai-go" onclick="runAI(${it.id})">生成摘要</button></div>
      <div class="body-text">${esc(it.body)}</div>
      ${receiptBtn}
      <div style="margin-top:14px"><button class="btn-ghost" onclick="flagUrgency(${it.id})">反馈「不该紧急」</button></div>
    </div>`;
  document.getElementById('scrim').classList.add('open');
  document.getElementById('drawer').classList.add('open');
}
function closeDrawer() { document.getElementById('scrim').classList.remove('open'); document.getElementById('drawer').classList.remove('open'); }

async function runAI(id) {
  const body = document.getElementById('ai-body'), go = document.getElementById('ai-go');
  go.disabled = true; go.textContent = 'AI 阅读中…';
  try { const r = await api(`/content/${id}/summarize`, { method: 'POST' }); body.classList.remove('muted'); body.textContent = r.summary; go.textContent = '已总结'; }
  catch (e) { body.textContent = '失败：' + e.message; go.disabled = false; }
}
async function confirmReceipt(id, level) {
  try { await api(`/content/${id}/receipt`, { method: 'POST', body: JSON.stringify({ level }) }); toast('已确认收到', 'ok'); }
  catch (e) { toast('确认失败：' + e.message, 'err'); }
}
async function flagUrgency(id) {
  try { await api(`/content/${id}/flag-urgency`, { method: 'POST' }); toast('已反馈，聚合达阈值将影响发布者紧急信用', 'info'); }
  catch (e) { toast(e.message, 'err'); }
}

/* ===================== 发布端 ===================== */
async function renderPublisher() {
  let grants = [], mine = [], reviews = [];
  try { grants = await api('/me/grants'); } catch {}
  try { mine = await api('/content/mine'); } catch {}
  try { reviews = await api('/reviews/pending'); } catch {}
  const me = state.me;
  const cats = ['活动', '竞赛', '教务通知', '党务'];
  document.getElementById('app').innerHTML = `
    <div class="pub-wrap">
      <div class="pub-left">
        <div class="panel"><div class="ph">当前发布者 · 实名</div>
          <div style="font-size:20px;font-weight:700">${esc(me.realName)}</div>
          <div class="verified" style="margin-top:6px">● 持有 ${grants.length} 份有效授权</div>
        </div>
        <div class="panel"><div class="ph">标准化发布</div>
          <div class="field"><label>分类<span class="req">*</span></label><div class="chips" id="cat">${cats.map(c => `<button class="chip-btn" data-v="${c}" onclick="pick('cat',this)">${c}</button>`).join('')}</div></div>
          <div class="field"><label>标题<span class="req">*</span></label><input class="in" id="f-title" placeholder="一句话说清这件事"/></div>
          <div class="field"><label>正文<span class="req">*</span></label><textarea class="in" id="f-body" placeholder="正文详情…"></textarea></div>
          <div class="field"><label>受众 · 组织范围<span class="hint">组织节点 ID，如 3=2301班；教学类可留空</span></label><input class="in" id="f-org" placeholder="3"/></div>
          <div class="field"><label>受众 · 选课维<span class="hint">仅教学类，格式 老师ID:科目</span></label><input class="in" id="f-course" placeholder="3:数据结构"/></div>
          <div class="field"><label>紧急度</label><div class="chips" id="urg">${['NORMAL','IMPORTANT','URGENT'].map(u=>`<button class="chip-btn" data-v="${u}" onclick="pick('urg',this)">${U_LABEL[u]}</button>`).join('')}</div>
            <input class="in" id="f-reason" placeholder="紧急理由（紧急必填）" style="margin-top:8px"/></div>
          <div class="submit-row"><button class="btn-primary" onclick="doPublish()">提交发布</button></div>
          <div id="pub-msg" class="flow-note"></div>
        </div>
      </div>
      <aside class="pub-right">
        <div class="panel"><div class="ph">待我审核 · ${reviews.length}</div><div id="rev">${reviews.map(reviewCard).join('') || '<div class="empty">暂无待审</div>'}</div></div>
        <div class="panel"><div class="ph">我发布的 · ${mine.length}</div>${mine.map(m=>`<div class="rev"><h4>${esc(m.title)}</h4><div class="rby">${esc(m.category)} · ${U_LABEL[m.urgency]} · <b>${esc(m.status)}</b> · risk ${esc(m.riskLevel||'-')}</div></div>`).join('') || '<div class="empty">还没有发布</div>'}</div>
      </aside>
    </div>`;
}
let form = { cat: '', urg: '' };
function pick(grp, el) {
  el.parentElement.querySelectorAll('.chip-btn').forEach(b => b.classList.remove('on'));
  el.classList.add('on'); form[grp] = el.getAttribute('data-v');
}
function reviewCard(r) {
  return `<div class="rev"><div class="rtop"><span class="u-pill ${(r.reviewMode==='MULTI'?'urgent':'important')}">${r.reviewMode}</span><span class="cat-pill">${esc(r.targetType)}</span></div>
    <h4>审核任务 #${r.id} → 目标#${r.targetId}</h4>
    <div class="racts"><button class="ok" onclick="review(${r.id},'approve')">通过</button><button class="no" onclick="review(${r.id},'reject')">退回</button></div></div>`;
}
async function review(id, act) {
  try { await api(`/reviews/${id}/${act}`, { method: 'POST', body: act === 'reject' ? JSON.stringify({ comment: '退回' }) : null }); toast(act === 'approve' ? '已通过' : '已退回', 'ok'); renderPublisher(); }
  catch (e) { toast(e.message, 'err'); }
}
async function doPublish() {
  const rules = [];
  const org = document.getElementById('f-org').value.trim();
  const course = document.getElementById('f-course').value.trim();
  if (org) rules.push({ orgId: Number(org) });
  if (course) { const [tid, subj] = course.split(':'); rules.push({ courseTeacherId: Number(tid), courseSubject: subj, courseTerm: '2026S' }); }
  const req = {
    category: form.cat, title: document.getElementById('f-title').value.trim(),
    body: document.getElementById('f-body').value.trim(), urgency: form.urg || 'NORMAL',
    urgencyReason: document.getElementById('f-reason').value.trim(), receiptLevel: 'NONE', rules,
  };
  const msg = document.getElementById('pub-msg');
  try {
    const r = await api('/content', { method: 'POST', body: JSON.stringify(req) });
    msg.textContent = `✓ 已提交：状态 ${r.status} / 风险档 ${r.riskLevel}`;
    setTimeout(renderPublisher, 800);
  } catch (e) { msg.textContent = '✗ ' + e.message; }
}

document.addEventListener('keydown', e => {
  if (e.key === 'Escape') { closeDrawer(); closeModal(); }
});

/* 启动：有令牌则进入应用（/me 失败会自动回登录页），否则显示登录页 */
if (state.token) { showApp(); render(); } else { showLogin(); }
