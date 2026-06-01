# 局域精准信息整合与传达平台 · 校内信息中枢

把正事从聊天软件里解放出来——只做事、不闲聊、不打扰、精准干净的校内信息中枢。

## 目录结构
```
NTK/
├── 技术架构方案.md        设计文档 (v0.3，三轮+两轮迭代)
├── backend/               Spring Boot 3.3.5 + Java17 + PostgreSQL16 后端
│   ├── src/main/java/com/campushub/
│   │   ├── identity   身份/标签(只读)/选课/组织树/标签申诉
│   │   ├── authority  分封授权(三不变量)/委托
│   │   ├── content    内容/受众规则/版本/生命周期/AI总结/教学栏
│   │   ├── audience   受众匹配引擎(三维:组织/标签/选课)
│   │   ├── review     审核路由引擎(风险分四档/SLA超时升级)
│   │   ├── notify     触达策略引擎(紧急度×时效/送达保证扇出/打扰偏好)
│   │   ├── receipt    回执(轻/强)
│   │   ├── urgency    紧急配额/反馈防刷/应急豁免
│   │   ├── search     搜索/历史/收藏
│   │   ├── security   附件扫描 + 内容DLP
│   │   └── common     审计/异常/组织运算/CORS
│   ├── src/main/resources/db/migration/V1__baseline.sql   全部DDL(22表)
│   └── seed.sql           开发种子数据
├── web/                   连真实后端的前端
│   ├── index.html
│   └── app-live.js
├── styles.css             Aurora 极光深色风样式（两套前端共用）
├── index.html / app.js / data.js   纯静态原型(离线可看)
└── tools/                 maven 3.9.9 + pg(免装版) + pg-init.ps1   （不入库）
```

## 运行（Windows / PowerShell）

```powershell
# 1. 启动 PostgreSQL（免装版，首次自动 initdb + 建库 campushub）
& 'E:\cc-project\NTK\tools\pg-init.ps1'

# 2. 启动后端（Flyway 自动迁移建表）
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-17.0.19.10-hotspot'
& 'E:\cc-project\NTK\tools\apache-maven-3.9.9\bin\mvn.cmd' -f 'E:\cc-project\NTK\backend\pom.xml' spring-boot:run

# 3. 灌入种子数据（另开一个 ! 终端）
$env:PGPASSWORD='postgres'
& 'E:\cc-project\NTK\tools\pg\pgsql\bin\psql.exe' -U postgres -h localhost -d campushub -f 'E:\cc-project\NTK\backend\seed.sql'

# 4. 打开前端
#    浏览器直接打开 E:\cc-project\NTK\web\index.html
#    右上角切换身份(林知微/班长/陈明/院长/校长) 与 学生端/发布端
```

健康检查：`GET http://localhost:8080/api/v1/health`

## 可配置环境变量

后端凭据与端口均可由环境变量覆盖，未设置时回退到本地开发默认值：

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/campushub` | 数据库连接串 |
| `DB_USERNAME` | `postgres` | 数据库账号 |
| `DB_PASSWORD` | `postgres` | 数据库密码（生产务必通过 env 注入，勿写库） |
| `SERVER_PORT` | `8080` | 服务端口 |
| `LOG_LEVEL` | `DEBUG` | `com.campushub` 日志级别（生产建议 `INFO`） |
| `CORS_ALLOWED_ORIGINS` | `*` | 跨域来源白名单（逗号分隔）；生产应收敛为具体域名 |
| `JWT_SECRET` | `dev-only-…` | JWT 签名密钥；**生产务必注入足够长的随机密钥** |
| `JWT_EXPIRES_MINUTES` | `720` | 令牌有效期（分钟） |

## 鉴权（JWT）

接口经 `Authorization: Bearer <token>` 鉴权，`/api/v1/auth/**` 与 `/api/v1/health` 免鉴权。

```bash
# 1. 登录换取令牌（学号/工号 + 开发口令）
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"userNo":"2023110258","password":"campus123"}'
# → {"token":"eyJ...","tokenType":"Bearer","expiresIn":43200,"user":{...}}

# 2. 携带令牌访问受保护接口
curl http://localhost:8080/api/v1/me -H "Authorization: Bearer <token>"

# 3. 修改本人口令（需令牌；校验原口令，新口令≥6 位且不得与原口令相同）
curl -X POST http://localhost:8080/api/v1/auth/change-password \
  -H "Authorization: Bearer <token>" -H "Content-Type: application/json" \
  -d '{"oldPassword":"campus123","newPassword":"newpass1"}'

# 4. 管理员重置他人口令（需令牌，且操作者须持校长根授权）
#    省略 newPassword 时服务端生成临时口令，仅在本次响应明文回传供线下转达
curl -X POST http://localhost:8080/api/v1/auth/reset-password \
  -H "Authorization: Bearer <校长token>" -H "Content-Type: application/json" \
  -d '{"userNo":"2023110201"}'
# → {"ok":true,"userNo":"2023110201","temporaryPassword":"ybQKGtaSqw"}
```

| 接口 | 鉴权 | 说明 |
|------|------|------|
| `POST /auth/login` | 免 | 学号/工号 + 口令换 JWT |
| `POST /auth/change-password` | 需令牌 | 改本人口令；原口令错 403、太短/同旧 400 |
| `POST /auth/reset-password` | 需令牌 + 校长根授权 | 重置他人口令；非管理员 403，操作落审计 |

前端 `web/index.html` 提供**真实登录页**（学号/工号 + 口令）：登录后令牌存 `localStorage`、刷新保持登录、`401` 自动回登录页；右上账号菜单可**修改口令 / 退出登录**。登录页列出演示账号、点击自动填入（口令 `campus123`）。

**口令以 BCrypt 哈希存储**于 `app_user.password_hash`（迁移 `V2`），登录用 `BCryptPasswordEncoder.matches` 校验，`@JsonIgnore` 确保哈希不外发。演示账号的初始口令统一为 `campus123`，由 `seed.sql` 以 BCrypt 哈希写入。令牌签发用 JDK 手写 HS256（无第三方依赖）。
> 生产：由实名权威源导入各账号自己的口令哈希；`password_hash` 为 NULL 的账号不可登录；务必注入 `JWT_SECRET`、收敛 `CORS_ALLOWED_ORIGINS`。

## 种子账号
| ID | 姓名 | 角色 |
|----|------|------|
| 1 | 赵正华 | 校长(全校根授权) |
| 2 | 周维 | 院长 |
| 3 | 陈明 | 数据结构任课老师 |
| 4 | 林知微 | 软件2301学生(团员+入党积极分子) |
| 5 | 高远 | 软件2301班长(团员) |

## 已验证的核心能力
- **分封三不变量**：子集律(越权403)/审核生效律/可收回级联
- **受众匹配三维**：组织(ltree)+身份标签+选课，精准排除、紧急度排序
- **审核风险分四档**：SELF/FILE/ONE/MULTI，未审核不触达，URGENT强制审、敏感党团多级审
- **紧急度治理**：配额超额降级、独立用户反馈扣信用、应急豁免、SLA超时升级
- **触达**：URGENT/回执写期扇出送达保证、紧急横幅可消除、临期提醒、打扰偏好
- **回执**：轻/强分级；**AI总结**缓存；**搜索/收藏**召回
- **安全**：附件扫描+内容DLP(身份证强制前置审)、全程审计可追溯

> 注：鉴权已用 JWT（见上「鉴权」节），口令校验为原型统一口令，生产换真实密码哈希。AI总结、附件扫描为桩实现，预留真实接入点。
