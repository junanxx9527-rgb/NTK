/* ============================================================
   局域精准信息整合与传达平台 — 原型数据层
   全部为模拟数据，用于演示「标签精准分发 / 分封审核 / 紧急度分级」
   ============================================================ */

/* —— 当前登录的学生（标签为硬性身份，不可自主修改） —— */
const CURRENT_STUDENT = {
  name: "林知微",
  studentId: "2023110258",
  realName: true,
  tags: {
    school: "南山大学",
    college: "计算机学院",
    class: "软件 2301 班",
    league: true,      // 共青团员
    party: true,       // 入党积极分子
  },
  // 该生的实际授课科目 → 决定教学栏目下出现哪些老师子栏
  courses: [
    { id: "math",    subject: "高等数学", teacher: "王立群" },
    { id: "physics", subject: "大学物理", teacher: "李慎之" },
    { id: "ds",      subject: "数据结构", teacher: "陈明" },
  ],
};

/* —— 当前登录的发布者（用于发布端演示）—— */
const CURRENT_PUBLISHER = {
  name: "陈明",
  realName: true,
  title: "数据结构 · 任课老师",
  level: 3,                       // 三级权限
  levelName: "任课老师 / 辅导员",
  grantedBy: "计算机学院 · 周院长",  // 由院长分封
  // 严格限定的发布范围（不可越级、不可超范围）
  scope: ["软件 2301 班", "软件 2302 班", "计科 2301 班"],
  canPublishCategories: ["教务通知", "竞赛"],
};

/* —— 紧急度分级：决定触达 / 打扰力度 —— */
const URGENCY = {
  normal:    { key: "normal",    label: "普通", reach: "静默入栏，不做任何提醒",        rank: 0 },
  important: { key: "important", label: "重要", reach: "栏目角标提示，不弹窗、不震动",   rank: 1 },
  urgent:    { key: "urgent",    label: "紧急", reach: "顶部横幅一次性提醒，可一键消除",  rank: 2 },
};

/* —— 权限分封层级（发布端展示用）—— */
const AUTH_LADDER = [
  { level: 1, role: "学校校长",        scope: "全校 · 任意标签群体",       grant: "可分封 / 审核 / 收回 全校权限" },
  { level: 2, role: "学院院长",        scope: "本学院 · 任意标签群体",     grant: "可分封 / 审核 / 收回 本院权限" },
  { level: 3, role: "任课老师 / 辅导员", scope: "所带班级 · 授课班级",       grant: "可分封班级干部权限" },
  { level: 4, role: "班长等班级干部",   scope: "仅本班学生群体",           grant: "无下放权限" },
];

/* —— 信息流（每条都带目标标签，前端按当前学生标签精准过滤）—— */
const FEED = [
  {
    id: "a1",
    category: "活动",
    urgency: "important",
    title: "“星火”校园科技文化节 · 主会场启动",
    publisher: "校团委 · 赵书记",
    publisherLevel: 1,
    period: "2026-06-05 至 2026-06-12",
    postedAt: "2026-06-01 09:20",
    // 目标人群：全校共青团员
    target: { school: "南山大学", league: true },
    targetDesc: "全校 · 共青团员",
    body: "为丰富校园文化生活，校团委定于六月举办第十八届校园科技文化节。主会场设于中心广场，含科技展、社团巡礼、文艺汇演三大板块。共青团员需在 6 月 4 日前完成线上签到，作为本学期团内活动学时认定依据。详细日程见附件。",
    aiSummary: "六月校园科技文化节启动；团员须 6/4 前线上签到，计入团内学时。",
    attachments: ["科技文化节日程安排.pdf", "签到二维码.png"],
  },
  {
    id: "a2",
    category: "活动",
    urgency: "normal",
    title: "计算机学院 · 优秀校友职业分享会",
    publisher: "计算机学院 · 周院长",
    publisherLevel: 2,
    period: "2026-06-08 19:00-21:00",
    postedAt: "2026-05-30 16:40",
    target: { school: "南山大学", college: "计算机学院" },
    targetDesc: "计算机学院 · 全体",
    body: "邀请到 2015 届校友、某头部企业架构师返校，分享从校园到一线工程师的成长路径与技术选型经验。地点：信息楼 A301，无需报名，座位有限先到先得。",
    aiSummary: "6/8 晚信息楼 A301，校友架构师分享职业成长，免报名先到先得。",
    attachments: [],
  },
  {
    id: "c1",
    category: "竞赛",
    urgency: "urgent",
    title: "中国大学生程序设计竞赛（CCPC）· 校内选拔报名截止提醒",
    publisher: "计算机学院 · 陈明",
    publisherLevel: 3,
    period: "报名截止 2026-06-03 23:59",
    postedAt: "2026-06-01 08:00",
    target: { school: "南山大学", college: "计算机学院" },
    targetDesc: "计算机学院 · 全体",
    body: "CCPC 校内选拔赛即将截止报名。三人组队，需在系统提交队伍信息与确认书。通过校选的队伍将代表学校参加区域赛，并获竞赛学分与训练资源支持。请尚未报名的同学抓紧时间。",
    aiSummary: "CCPC 校选 6/3 截止报名，三人组队，胜出可代表学校打区域赛。",
    attachments: ["CCPC校选报名指南.pdf", "组队确认书.docx"],
  },
  {
    id: "c2",
    category: "竞赛",
    urgency: "normal",
    title: "全国大学生数学竞赛 · 赛前辅导安排",
    publisher: "数学学院 · 教务办",
    publisherLevel: 2,
    period: "2026-06-10 起每周三",
    postedAt: "2026-05-28 11:10",
    target: { school: "南山大学" },
    targetDesc: "全校 · 全体",
    body: "面向有意参加全国大学生数学竞赛的同学开设赛前辅导，每周三晚开讲，覆盖高数、线代强化专题。自愿参加，名单见报名表。",
    aiSummary: "数学竞赛赛前辅导 6/10 起每周三晚，自愿参加。",
    attachments: ["辅导专题大纲.pdf"],
  },
  {
    id: "t1",
    category: "教学",
    course: "ds",
    urgency: "important",
    title: "第 13 周作业：实现一个支持区间查询的线段树",
    publisher: "数据结构 · 陈明",
    publisherLevel: 3,
    period: "截止 2026-06-07 23:59",
    postedAt: "2026-06-01 10:05",
    target: { school: "南山大学", college: "计算机学院", class: "软件 2301 班" },
    targetDesc: "软件 2301 班",
    body: "请独立完成线段树的构建、单点更新与区间求和，提交源码与测试用例。提交至课程平台对应作业项，逾期按 80% 计分。允许使用任意语言，但需附简要复杂度分析。",
    aiSummary: "数据结构作业：实现线段树（建树/单点更新/区间求和）+复杂度分析，6/7 截止。",
    attachments: ["作业13_说明.pdf", "测试数据样例.zip"],
  },
  {
    id: "t2",
    category: "教学",
    course: "math",
    urgency: "normal",
    title: "高等数学 · 第十章 习题课调课通知",
    publisher: "高等数学 · 王立群",
    publisherLevel: 3,
    period: "调整为 2026-06-04 第 3-4 节",
    postedAt: "2026-05-31 14:30",
    target: { school: "南山大学", college: "计算机学院", class: "软件 2301 班" },
    targetDesc: "软件 2301 班",
    body: "原定周五的习题课因故调整至周四第 3-4 节，地点不变（理教 B204）。请相互转告，本次讲解多元函数极值与拉格朗日乘数法。",
    aiSummary: "高数习题课改到 6/4 第3-4节，理教B204，讲多元极值与拉格朗日乘数法。",
    attachments: [],
  },
  {
    id: "t3",
    category: "教学",
    course: "physics",
    urgency: "normal",
    title: "大学物理 · 实验报告提交与分组",
    publisher: "大学物理 · 李慎之",
    publisherLevel: 3,
    period: "截止 2026-06-09",
    postedAt: "2026-05-29 09:00",
    target: { school: "南山大学", college: "计算机学院", class: "软件 2301 班" },
    targetDesc: "软件 2301 班",
    body: "“用单摆测重力加速度”实验报告于本周内提交，两人一组，组内须各自记录原始数据。模板见附件，手写或打印均可。",
    aiSummary: "物理实验报告（单摆测g）6/9截止，两人一组各记原始数据。",
    attachments: ["实验报告模板.docx"],
  },
  {
    id: "p1",
    category: "活动",
    urgency: "important",
    title: "入党积极分子 · 党课结业考核安排",
    publisher: "校党委组织部",
    publisherLevel: 1,
    period: "2026-06-14 14:00",
    postedAt: "2026-06-01 11:00",
    target: { school: "南山大学", party: true },
    targetDesc: "全校 · 入党积极分子",
    body: "本期入党积极分子培训班结业考核定于 6 月 14 日下午进行，闭卷，范围为党章与发展党员流程。请携带学生证与培训证。考核结果作为后续发展对象推荐依据。",
    aiSummary: "入党积极分子结业考核 6/14 下午闭卷，考党章与发展流程，带证件。",
    attachments: ["党课复习提纲.pdf"],
  },
];

/* —— 发布端：待审核队列（下级提交，等待上级审核才生效）—— */
const REVIEW_QUEUE = [
  {
    id: "r1",
    category: "活动",
    urgency: "normal",
    title: "软件 2301 班 · 期末班级团建报名",
    submittedBy: "软件 2301 班 · 班长 高远",
    submitterLevel: 4,
    target: "软件 2301 班",
    body: "拟于期末考试结束后组织班级团建，地点待定，请同学填写意向与可参加时间。",
    status: "pending",   // pending / approved / rejected
  },
  {
    id: "r2",
    category: "竞赛",
    urgency: "important",
    title: "软件 2302 班 · 推荐参加院级算法赛名单",
    submittedBy: "软件 2302 班 · 学习委员 沈乐",
    submitterLevel: 4,
    target: "软件 2302 班",
    body: "根据平时成绩与意愿，推荐 5 名同学参加院级算法赛，名单见正文，请老师审核。",
    status: "pending",
  },
];

/* 暴露到全局，供 app.js 使用（零构建、无模块打包） */
window.__DATA__ = {
  CURRENT_STUDENT, CURRENT_PUBLISHER, URGENCY,
  AUTH_LADDER, FEED, REVIEW_QUEUE,
};
