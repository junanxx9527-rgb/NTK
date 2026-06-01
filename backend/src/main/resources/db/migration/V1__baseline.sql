-- ============================================================
-- 校内信息中枢 · 基线 Schema (v0.3)
-- 对应《技术架构方案.md》§2 领域模型全表
-- 约定：时间一律 TIMESTAMPTZ；枚举用 VARCHAR + CHECK；多值标签用 TEXT[]
-- ============================================================

-- 组织树范围运算 / 中文模糊搜索 所需扩展
CREATE EXTENSION IF NOT EXISTS ltree;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- ------------------------------------------------------------
-- §2.1 组织树（学校/学院/班级/组/虚拟节点 统一一棵树）
-- ------------------------------------------------------------
CREATE TABLE org_node (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type      VARCHAR(16) NOT NULL CHECK (type IN ('SCHOOL','COLLEGE','CLASS','GROUP','VIRTUAL')),
    name      VARCHAR(128) NOT NULL,
    parent_id BIGINT REFERENCES org_node(id),
    path      LTREE NOT NULL,
    UNIQUE (parent_id, name)
);
CREATE INDEX idx_org_path ON org_node USING GIST (path);

-- ------------------------------------------------------------
-- §2.1 用户（标签业务侧只读，写入归权威同步源）
-- ------------------------------------------------------------
CREATE TABLE app_user (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    real_name   VARCHAR(64) NOT NULL,
    user_no     VARCHAR(32) UNIQUE,                 -- 学号/工号
    phone       VARCHAR(20),
    verified    BOOLEAN NOT NULL DEFAULT FALSE,     -- 实名认证：发布权前置
    school_id   BIGINT REFERENCES org_node(id),
    college_id  BIGINT REFERENCES org_node(id),
    class_id    BIGINT REFERENCES org_node(id),     -- 可空（边界人群）
    home_org_id BIGINT NOT NULL REFERENCES org_node(id),  -- 兜底挂靠节点
    lifecycle   VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
                CHECK (lifecycle IN ('PENDING','ACTIVE','LEFT')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_user_class ON app_user(class_id);

-- 身份标志 + 角色标签（团员/积极分子/教师/辅导员…），用户不可写
CREATE TABLE user_tag (
    user_id   BIGINT NOT NULL REFERENCES app_user(id),
    tag_key   VARCHAR(32) NOT NULL,
    tag_value VARCHAR(64) NOT NULL DEFAULT 'true',
    source    VARCHAR(32) NOT NULL,                 -- 权威来源系统，审计用
    synced_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, tag_key)
);

-- §2.1 标签异议申诉：不可改 ≠ 不可纠错
CREATE TABLE tag_dispute (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       BIGINT NOT NULL REFERENCES app_user(id),
    field         VARCHAR(32) NOT NULL,             -- class_id | tag:LEAGUE_MEMBER ...
    claimed_value VARCHAR(128),
    reason        TEXT NOT NULL,
    status        VARCHAR(16) NOT NULL DEFAULT 'OPEN'
                  CHECK (status IN ('OPEN','VERIFYING','FIXED','REJECTED')),
    handler_id    BIGINT REFERENCES app_user(id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at   TIMESTAMPTZ
);

-- ------------------------------------------------------------
-- §2.2 选课关系（教学内容一等受众维度）
-- ------------------------------------------------------------
CREATE TABLE enrollment (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id BIGINT NOT NULL REFERENCES app_user(id),
    teacher_id BIGINT NOT NULL REFERENCES app_user(id),
    subject    VARCHAR(64) NOT NULL,
    class_id   BIGINT REFERENCES org_node(id),
    term       VARCHAR(16) NOT NULL,
    UNIQUE (student_id, teacher_id, subject, term)
);
CREATE INDEX idx_enroll_teacher ON enrollment(teacher_id, subject, term);
CREATE INDEX idx_enroll_student ON enrollment(student_id, term);

-- ------------------------------------------------------------
-- §2.3 权限分封 / 委托代发
-- ------------------------------------------------------------
CREATE TABLE authority_grant (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    grantee_id       BIGINT NOT NULL REFERENCES app_user(id),
    level            SMALLINT NOT NULL,             -- 1校长 2院长 3老师/辅导员 4班干部
    scope_org_id     BIGINT NOT NULL REFERENCES org_node(id),
    scope_categories TEXT[] NOT NULL,
    granted_by       BIGINT REFERENCES app_user(id),
    status           VARCHAR(16) NOT NULL DEFAULT 'PENDING'
                     CHECK (status IN ('PENDING','ACTIVE','REVOKED')),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    revoked_at       TIMESTAMPTZ
);
CREATE INDEX idx_grant_grantee ON authority_grant(grantee_id, status);

CREATE TABLE delegation (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    principal_id     BIGINT NOT NULL REFERENCES app_user(id),  -- 署名人(权限来源)
    delegate_id      BIGINT NOT NULL REFERENCES app_user(id),  -- 实际代发人
    scope_org_id     BIGINT REFERENCES org_node(id),
    scope_categories TEXT[],
    status           VARCHAR(16) NOT NULL DEFAULT 'ACTIVE'
                     CHECK (status IN ('ACTIVE','REVOKED')),
    expires_at       TIMESTAMPTZ
);

-- ------------------------------------------------------------
-- §2.4 内容与生命周期
-- ------------------------------------------------------------
CREATE TABLE content_item (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    publisher_id    BIGINT NOT NULL REFERENCES app_user(id),
    on_behalf_of    BIGINT REFERENCES app_user(id),    -- 代发署名人
    co_publishers   BIGINT[] NOT NULL DEFAULT '{}',     -- 联合发文
    cited_grant_ids BIGINT[] NOT NULL,                  -- 援引授权集合(并集)
    category        VARCHAR(32) NOT NULL,
    title           VARCHAR(200) NOT NULL,
    body            TEXT NOT NULL,
    period_start    TIMESTAMPTZ,
    period_end      TIMESTAMPTZ,
    time_type       VARCHAR(16) NOT NULL DEFAULT 'NONE'
                    CHECK (time_type IN ('NONE','TASK_DEADLINE','EVENT_TIME')),
    time_at         TIMESTAMPTZ,
    remind_before   INTERVAL,
    urgency         VARCHAR(16) NOT NULL
                    CHECK (urgency IN ('NORMAL','IMPORTANT','URGENT')),
    urgency_reason  TEXT,
    emergency       BOOLEAN NOT NULL DEFAULT FALSE,     -- 特急(先发后审,白名单)
    receipt_level   VARCHAR(8) NOT NULL DEFAULT 'NONE'
                    CHECK (receipt_level IN ('NONE','LIGHT','STRONG')),
    risk_level      VARCHAR(16) CHECK (risk_level IN ('SELF','FILE','ONE','MULTI')),
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING'
                    CHECK (status IN ('DRAFT','PENDING','APPROVED','PUBLISHED','REJECTED','EXPIRED','REVOKED')),
    current_version INT NOT NULL DEFAULT 1,
    ai_summary      TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,
    -- 中文模糊搜索：title/body 走 pg_trgm（simple 分词对中文无效，用 trigram 兜底）
    search_text     TEXT GENERATED ALWAYS AS (coalesce(title,'') || ' ' || coalesce(body,'')) STORED
);
CREATE INDEX idx_content_status_cat ON content_item(status, category);
CREATE INDEX idx_content_publisher ON content_item(publisher_id);
CREATE INDEX idx_content_search ON content_item USING GIN (search_text gin_trgm_ops);

-- 更正版本：改通知留版本，关键字段变更触发更正广播/STRONG回执重置
CREATE TABLE content_revision (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    content_id     BIGINT NOT NULL REFERENCES content_item(id),
    version        INT NOT NULL,
    body           TEXT,
    time_at        TIMESTAMPTZ,
    changed_fields TEXT[] NOT NULL,
    editor_id      BIGINT NOT NULL REFERENCES app_user(id),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (content_id, version)
);

CREATE TABLE attachment (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    content_id  BIGINT NOT NULL REFERENCES content_item(id),
    file_name   VARCHAR(255) NOT NULL,
    object_key  VARCHAR(512) NOT NULL,
    size_bytes  BIGINT,
    mime        VARCHAR(128),
    scan_status VARCHAR(16) NOT NULL DEFAULT 'PENDING'
                CHECK (scan_status IN ('PENDING','CLEAN','INFECTED','REJECTED'))
);

-- ------------------------------------------------------------
-- §2.5 受众规则（组织/身份/选课 三维，OR/AND）
-- ------------------------------------------------------------
CREATE TABLE audience_rule (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    content_id        BIGINT NOT NULL REFERENCES content_item(id),
    org_id            BIGINT REFERENCES org_node(id),
    require_tags      TEXT[] NOT NULL DEFAULT '{}',
    course_teacher_id BIGINT REFERENCES app_user(id),
    course_subject    VARCHAR(64),
    course_term       VARCHAR(16)
);
CREATE INDEX idx_rule_content ON audience_rule(content_id);

-- ------------------------------------------------------------
-- §2.6 审核：风险分路由 / 越级申诉
-- ------------------------------------------------------------
CREATE TABLE review_task (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    target_type    VARCHAR(16) NOT NULL CHECK (target_type IN ('CONTENT','GRANT')),
    target_id      BIGINT NOT NULL,
    reviewer_id    BIGINT NOT NULL REFERENCES app_user(id),
    review_mode    VARCHAR(16) NOT NULL CHECK (review_mode IN ('ONE','MULTI')),
    due_at         TIMESTAMPTZ,                       -- 审核 SLA
    escalated_from BIGINT REFERENCES app_user(id),    -- 超时升级来源
    status         VARCHAR(16) NOT NULL DEFAULT 'PENDING'
                   CHECK (status IN ('PENDING','APPROVED','REJECTED')),
    comment        TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    decided_at     TIMESTAMPTZ
);
CREATE INDEX idx_review_reviewer ON review_task(reviewer_id, status);

CREATE TABLE review_appeal (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    content_id   BIGINT NOT NULL REFERENCES content_item(id),
    appellant_id BIGINT NOT NULL REFERENCES app_user(id),
    reason       TEXT NOT NULL,
    status       VARCHAR(16) NOT NULL DEFAULT 'OPEN'
                 CHECK (status IN ('OPEN','UPHELD','DISMISSED')),
    decider_id   BIGINT REFERENCES app_user(id),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ------------------------------------------------------------
-- §2.7 紧急度治理：配额 / 反馈 / 应急豁免
-- ------------------------------------------------------------
CREATE TABLE urgency_quota (
    publisher_id   BIGINT NOT NULL REFERENCES app_user(id),
    week           VARCHAR(8) NOT NULL,               -- ISO 周，如 2026-W23
    base_quota     SMALLINT NOT NULL DEFAULT 2,
    audience_bonus SMALLINT NOT NULL DEFAULT 0,
    used           SMALLINT NOT NULL DEFAULT 0,
    credit         SMALLINT NOT NULL DEFAULT 100,
    PRIMARY KEY (publisher_id, week)
);

CREATE TABLE urgency_feedback (
    content_id BIGINT NOT NULL REFERENCES content_item(id),
    user_id    BIGINT NOT NULL REFERENCES app_user(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (content_id, user_id)
);

CREATE TABLE emergency_window (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    scope_org_id BIGINT NOT NULL REFERENCES org_node(id),
    declared_by  BIGINT NOT NULL REFERENCES app_user(id),
    start_at     TIMESTAMPTZ NOT NULL,
    end_at       TIMESTAMPTZ NOT NULL,
    reason       TEXT NOT NULL
);

-- ------------------------------------------------------------
-- §2.8 触达：送达保证(写期扇出) / 打扰偏好
-- ------------------------------------------------------------
CREATE TABLE delivery (
    content_id BIGINT NOT NULL REFERENCES content_item(id),
    user_id    BIGINT NOT NULL REFERENCES app_user(id),
    channel    VARCHAR(16) NOT NULL DEFAULT 'INAPP'
               CHECK (channel IN ('INAPP','PUSH','SMS')),
    state      VARCHAR(16) NOT NULL DEFAULT 'QUEUED'
               CHECK (state IN ('QUEUED','DELIVERED','FAILED','READ')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (content_id, user_id, channel)
);
CREATE INDEX idx_delivery_user ON delivery(user_id, state);

CREATE TABLE notify_pref (
    user_id         BIGINT PRIMARY KEY REFERENCES app_user(id),
    quiet_start     TIME,
    quiet_end       TIME,
    mute_categories TEXT[] NOT NULL DEFAULT '{}'
);

-- ------------------------------------------------------------
-- §2.9 回执（轻/强分级）
-- ------------------------------------------------------------
CREATE TABLE receipt (
    content_id   BIGINT NOT NULL REFERENCES content_item(id),
    user_id      BIGINT NOT NULL REFERENCES app_user(id),
    level        VARCHAR(8) NOT NULL CHECK (level IN ('LIGHT','STRONG')),
    confirmed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (content_id, user_id)
);

-- ------------------------------------------------------------
-- §5 接收端：收藏（搜索/历史用既有内容表）
-- ------------------------------------------------------------
CREATE TABLE bookmark (
    user_id     BIGINT NOT NULL REFERENCES app_user(id),
    content_id  BIGINT NOT NULL REFERENCES content_item(id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, content_id)
);

-- ------------------------------------------------------------
-- §10 全程审计日志
-- ------------------------------------------------------------
CREATE TABLE audit_log (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_id   BIGINT REFERENCES app_user(id),
    action     VARCHAR(48) NOT NULL,                  -- PUBLISH/REVIEW/REVOKE/CORRECT/GRANT/...
    target_type VARCHAR(32),
    target_id  BIGINT,
    detail     JSONB,
    trace_id   VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_target ON audit_log(target_type, target_id);
CREATE INDEX idx_audit_actor ON audit_log(actor_id, created_at);
