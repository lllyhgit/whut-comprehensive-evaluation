# 综测系统五组全量表结构分析

## 一、总览：19 张表，5 个业务模块

```
┌────────────────────────────────────────────────────────────────────┐
│                     whut-comprehensive-evaluation                  │
│                         数据库表全景图                              │
├────────────┬──────────────────┬────────────┬───────────────────────┤
│   Group A  │    Group B       │  Group C   │  Group D   Group E    │
│  身份组织  │   学生申请       │  审核流程  │  成绩汇总  平台治理  │
│  (9 张表)  │   (3 张表)      │  (1 张表)  │  (2 张表)  (4 张表)  │
├────────────┼──────────────────┼────────────┼───────────────────────┤
│ iam_user   │ submission       │ review_log │ record     category  │
│ org_unit   │ fact             │            │ component  item      │
│ membership │ attachment       │            │            asset      │
│ role       │                  │            │            entry      │
│ permission │                  │            │                       │
│ role_perm  │                  │            │                       │
│ assignment │                  │            │                       │
│ scope_rule │                  │            │                       │
│ session    │                  │            │                       │
└────────────┴──────────────────┴────────────┴───────────────────────┘
```

---

## 二、为什么需要这么多张表？

### 核心原因：RBAC + 数据范围隔离 + 审计追踪 = 安全合规的综测系统

一套能真正上线的综测系统，不是一张申请表就够了。它必须解决六个独立关注点：

| 关注点 | 负责组 | 表数量 | 为什么不能省 |
|--------|--------|--------|-------------|
| **身份与组织** | A | 5 | 用户是谁？属于哪个班？组织树怎么变化？ |
| **权限与范围** | A | 4 | 谁能审？审哪些人？班长/辅导员/学院的管辖边界不同 |
| **申请与事实** | B | 3 | 申请了什么？每一项得多少分？附了什么材料？ |
| **审核追踪** | C | 1 | 谁在什么时间做了什么决定？为什么退回？ |
| **成绩冻结** | D | 2 | 最终分数多少？每个分项从哪里来？导入还是申请？ |
| **平台元数据** | E | 4 | 有哪些大类/子项可以申请？文件存在哪？公共模板有哪些？ |

这些关注点如果硬揉进 3-5 张表，会导致：
- 权限逻辑写在代码里，换一个角色就要改代码
- 审核轨迹丢失，无法追溯"谁改了分数"
- 一条 SQL 查不出"班长能看到的待审申请"（权限与业务耦合）
- 导入成绩和申请成绩混在一起，无法区分来源

---

## 三、每张表的职责 & 对外关联

### 1. `iam_user` — 用户主表（A 组）

```
┌──────────────────────────────────────────┐
│               iam_user                   │
│  id (PK)        BIGINT                   │
│  user_no        学号/工号，UNIQUE        │
│  user_name      姓名                     │
│  email / phone  联系方式                  │
│  password_hash  密码（HS256 JWT 签发）    │
│  status         状态 ACTIVE/LOCKED/DISABLED│
└────────────┬─────────────────────────────┘
             │ 1:N
             ├──► org_membership.user_id      "用户属于哪些组织"
             ├──► user_role_assignment.user_id "用户被分配了什么角色"
             ├──► iam_session.user_id          "用户登录会话"
             ├──► application_submission.applicant_user_id  "学生提交的申请"
             ├──► application_review_log.reviewer_id       "审核人的审核记录"
             ├──► final_record.student_user_id             "学生最终成绩"
             └──► file_asset.uploader_user_id              "文件上传者"
```

### 2. `org_unit` — 组织树（A 组）

```
┌──────────────────────────────────────────┐
│               org_unit                   │
│  id (PK)        BIGINT                   │
│  parent_id      FK → org_unit.id (自引用)│
│  unit_type      类型 SCHOOL/COLLEGE/GRADE/DEPT/CLASS│
│  unit_code      编码，UNIQUE              │
│  unit_name      名称                      │
│  path           物化路径 /WHUT/CS/CS2022/CS2201│
│  status         状态                      │
└────────────┬─────────────────────────────┘
             │ 1:N
             ├──► org_unit.parent_id         "树形层级：学校→学院→年级→班级"
             ├──► org_membership.org_unit_id  "谁在这个组织里"
             ├──► user_role_assignment.org_unit_id "角色分配在哪个组织范围"
             ├──► iam_scope_rule.org_unit_id  "数据范围限定到哪个组织"
             ├──► application_submission.org_unit_id "申请来自哪个班级"
             └──► public_attachment_entry.scope_value "公共附件对哪些组织可见"
```

### 3. `org_membership` — 用户-组织归属（A 组）

```
┌──────────────────────────────────────────┐
│            org_membership                │
│  id (PK)        BIGINT                   │
│  user_id        FK → iam_user.id         │
│  org_unit_id    FK → org_unit.id         │
│  membership_type STUDENT/COUNSELOR/TEACHER/ADMIN│
│  is_primary     是否主组织                │
│  status         ACTIVE/INACTIVE           │
│  joined_at/left_at 入/离时间              │
└──────────────────────────────────────────┘
职责：记录用户在组织中的身份（学生属于班级，辅导员属于学院）。
     解耦用户和组织，一个人可以属于多个组织（如双学位）。
```

### 4. `iam_role` — 角色模板（A 组）

```
┌──────────────────────────────────────────┐
│              iam_role                    │
│  id (PK)        BIGINT                   │
│  role_code      角色编码，UNIQUE (STUDENT/CLASS_MONITOR/COUNSELOR/...)│
│  role_name      角色名称                  │
│  role_scope     范围 SELF/ORG_UNIT/ORG_SUBTREE/ALL│
└──────────────────────────────────────────┘
职责：定义系统中有哪些角色。角色是权限的集合模板，不直接绑用户。
```

### 5. `iam_permission` — 权限字典（A 组）

```
┌──────────────────────────────────────────┐
│            iam_permission                │
│  id (PK)        BIGINT                   │
│  permission_code 权限编码，UNIQUE         │
│  permission_name 权限名称                 │
│  permission_group 分组 (student/manage)   │
└──────────────────────────────────────────┘
职责：定义系统有哪些操作权限（如 application.review、manage.review.view）。
     权限是最小操作单元，不直接绑用户。
```

### 6. `iam_role_permission` — 角色-权限关联（A 组）

```
┌──────────────────────────────────────────┐
│         iam_role_permission              │
│  id (PK)        BIGINT                   │
│  role_id        FK → iam_role.id         │
│  permission_id  FK → iam_permission.id   │
└──────────────────────────────────────────┘
职责：角色有哪些权限。这是经典的 RBAC 中间表。
     例：COUNSELOR → manage.review.view（辅导员可以看审核页）。
```

### 7. `iam_user_role_assignment` — 用户-角色分配（A 组）

```
┌──────────────────────────────────────────┐
│      iam_user_role_assignment            │
│  id (PK)        BIGINT                   │
│  user_id        FK → iam_user.id         │
│  role_id        FK → iam_role.id         │
│  org_unit_id    FK → org_unit.id          │
│  source_type    SYSTEM/MANUAL             │
│  effective_from/effective_to 生效时间窗口  │
│  status         ACTIVE/INACTIVE/EXPIRED   │
└────────────┬─────────────────────────────┘
             │ 1:N
             └──► iam_scope_rule.assignment_id  "该分配的数据范围规则"
职责：给用户在某个组织范围内分配角色。是权限查询的入口点。
     例：刘敏(user=1010) 在 计算机学院(org=2002) 被分配为 辅导员(role=4003)。
```

### 8. `iam_scope_rule` — 数据范围规则（A 组）

```
┌──────────────────────────────────────────┐
│           iam_scope_rule                 │
│  id (PK)        BIGINT                   │
│  assignment_id  FK → user_role_assignment.id│
│  permission_code 针对哪个权限的范围规则    │
│  scope_type     范围类型 SELF/ALL/ORG_UNIT/ORG_SUBTREE/CATEGORY/ITEM/...│
│  org_unit_id    FK → org_unit.id (可选)   │
│  category_code  限定分类 (可选)            │
│  item_code      限定子项 (可选)            │
│  expression_json 扩展表达式 (可选)         │
│  priority       优先级                    │
└──────────────────────────────────────────┘
职责：这是整个系统的核心安全表！定义"某个用户在某个权限上的数据可见范围"。
     例：刘敏对 manage.review.view 的范围是 ORG_SUBTREE 2002（可见整个计算机学院）。
     运行时，A 组四阶段管线将这些规则翻译成 SQL WHERE 条件：
       org_path LIKE '%/2002/%'
```

### 9. `iam_session` — 登录会话（A 组）

```
┌──────────────────────────────────────────┐
│             iam_session                  │
│  id (PK)        BIGINT                   │
│  user_id        FK → iam_user.id         │
│  token_id       令牌ID，UNIQUE            │
│  login_ip / user_agent 登录来源           │
│  expired_at     过期时间                  │
│  status         ACTIVE/EXPIRED/REVOKED    │
└──────────────────────────────────────────┘
职责：JWT 无状态会话的数据库侧记录，用于强制下线、审计登录日志。
```

---

### 10. `application_submission` — 申请表头（B 组）

```
┌──────────────────────────────────────────┐
│       application_submission             │
│  id (PK)        BIGINT                   │
│  applicant_user_id FK → iam_user.id      │
│  org_unit_id       FK → org_unit.id       │
│  category_code     → evaluation_category.category_code│
│  item_code         → evaluation_item.item_code        │
│  academic_year / term  学年 / 学期         │
│  title / description   标题 / 描述         │
│  status          状态 SUBMITTED/DRAFT/APPROVED/REJECTED/RETURNED/WITHDRAWN│
│  submitted_at    提交时间                  │
│  version         乐观锁版本号              │
└────────────┬─────────────────────────────┘
             │ 1:N
             ├──► application_fact.application_id      "该申请的得分事实"
             ├──► application_attachment.application_id "该申请的附件"
             └──► application_review_log.application_id "该申请的审核轨迹"

状态机：DRAFT → SUBMITTED → APPROVED/REJECTED/RETURNED
                        └──→ WITHDRAWN
        RETURNED → DRAFT(修改后) → SUBMITTED
```

### 11. `application_fact` — 申请事实明细（B 组）

```
┌──────────────────────────────────────────┐
│           application_fact               │
│  id (PK)        BIGINT                   │
│  application_id FK → submission.id       │
│  score_value    得分值 DECIMAL(10,2)      │
│  display_text   展示文案                  │
│  evidence_count 证明材料数量              │
│  extra_json     扩展信息 (选项code/服务时长/等) │
└──────────────────────────────────────────┘
职责：记录每项申请的得分细节。为什么从 submission 拆出来？
     因为一个申请可能对应多个得分项（如竞赛既有个人奖又有团队奖），
     或者评委需要手动调整分数。fact 是 C 组审核通过后 D 组汇总的数据源之一。
     注意：score_value 是"申请者声称的分数"，最终以 D 组 final_record 为准。
```

### 12. `application_attachment` — 申请附件绑定（B 组）

```
┌──────────────────────────────────────────┐
│        application_attachment            │
│  id (PK)        BIGINT                   │
│  application_id FK → submission.id       │
│  file_id        → file_asset.file_id     │
│  selected_source SELF_UPLOAD/PUBLIC_POOL │
│  sort_no        排序                      │
│  snapshot_*     附件快照 (文件名/类型/大小/key)│
└──────────────────────────────────────────┘
职责：绑定申请与证明文件。冗余了文件快照字段(snapshot_*)，
     这样即使原文件被删除/替换，审核仍能看到当时提交的版本。
```

---

### 13. `application_review_log` — 审核轨迹（C 组）

```
┌──────────────────────────────────────────┐
│         application_review_log           │
│  id (PK)        BIGINT                   │
│  application_id FK → submission.id       │
│  action         动作 APPROVE/RETURN/REJECT/WITHDRAW│
│  reviewer_id    FK → iam_user.id         │
│  review_role    审核人角色                │
│  reason         理由 (通过评语 或 退回原因)│
│  reviewed_at    审核时间                  │
└──────────────────────────────────────────┘
职责：完整的审核审计轨迹。每一笔审核操作都记录在此。
     支持"谁在什么时候做了什么决定"的追溯。
     这是 C 组唯一建的表——审核不改变申请本身的结构，
     application_submission.status 的变更由 C 组应用层通过乐观锁更新。
```

---

### 14. `final_record` — 学生学年最终成绩（D 组）

```
┌──────────────────────────────────────────┐
│             final_record                 │
│  id (PK)        BIGINT                   │
│  student_user_id FK → iam_user.id        │
│  academic_year   学年                     │
│  status          状态 DRAFT/SUBMITTED/CONFIRMED│
│  moral_total      德育总分               │
│  intellectual_total 智育总分             │
│  physical_total    体育总分               │
│  labor_total       劳育总分               │
│  grand_total       综测总分               │
│  submitted_at / confirmed_at 提交/确认时间│
│  version          乐观锁版本号            │
└────────────┬─────────────────────────────┘
             │ 1:N
             └──► final_component_score.final_record_id  "每个分项的明细"
职责：每个学生每学年一条最终成绩记录。总分 = 四个大类之和。
     与 application_submission 的关系：审核通过的申请是计算 final_record 的输入源，
     但不是唯一来源——还有 MANUAL（手动补录）和 IMPORT（批量导入）。
```

### 15. `final_component_score` — 冻结分项明细（D 组）

```
┌──────────────────────────────────────────┐
│        final_component_score             │
│  id (PK)        BIGINT                   │
│  final_record_id FK → final_record.id    │
│  category_code   大类                     │
│  item_code       子项                     │
│  score_value     得分                     │
│  display_text    展示文案                 │
│  source_type     来源 APPLICATION/MANUAL/IMPORT│
│  source_ref_id   来源引用ID (如 application_id 或 import_job_id)│
└──────────────────────────────────────────┘
职责：记录总分是由哪些分项构成的。来源可追溯——是来自申请(APPLICATION:21001)、
     手动补录(MANUAL:xxx)还是导入(IMPORT:xxx)。D 组可以"溯源到每一分"。
```

---

### 16. `evaluation_category` — 综测大类定义（E 组）

```
┌──────────────────────────────────────────┐
│         evaluation_category              │
│  id (PK)        BIGINT                   │
│  category_code  UNIQUE (MORAL/INTELLECTUAL/SPORTS/LABOR/...)│
│  category_name  内部名称                  │
│  display_name   展示名称                  │
│  description    说明                      │
│  sort_no        排序                      │
│  status         状态 ACTIVE/INACTIVE      │
└──────────────────────────────────────────┘
职责：定义系统中有哪些综测大类。B 组的 category_code 引用此表。
     INACTIVE 的大类（如 RESERVE_*）不会被学生看到，用于未来扩展。
```

### 17. `evaluation_item` — 综测子项定义（E 组）

```
┌──────────────────────────────────────────┐
│           evaluation_item                │
│  id (PK)        BIGINT                   │
│  category_code  → evaluation_category    │
│  item_code      UNIQUE                   │
│  item_name      子项名称                  │
│  apply_mode     申请模式 STUDENT_APPLY/TEACHER_IMPORT│
│  review_mode    审核模式 COUNSELOR_REVIEW/COLLEGE_REVIEW/SYSTEM_PASS│
│  score_mode     计分模式 MANUAL/OPTION/IMPORT│
│  cap_rule_json  封顶规则 {"maxPoints":3.0, "allowOverflow":false}│
│  description    说明                      │
│  sort_no / status 排序 / 状态             │
└──────────────────────────────────────────┘
职责：定义每个子项的规则——谁来申请？谁审核？怎么计分？上限多少？
     这是整个系统的"业务规则元数据中心"。
```

### 18. `file_asset` — 文件主表（E 组）

```
┌──────────────────────────────────────────┐
│              file_asset                  │
│  id (PK)        BIGINT                   │
│  file_id        UNIQUE (FILE-xxxx)       │
│  storage_key    OSS 存储路径              │
│  bucket         OSS Bucket               │
│  original_filename 原始文件名             │
│  content_type / size  文件类型 / 大小     │
│  uploader_user_id FK → iam_user.id       │
│  uploader_type  USER/ADMIN/SYSTEM        │
│  upload_channel SELF_UPLOAD/ADMIN_UPLOAD/SYSTEM_IMPORT│
│  status         状态 ACTIVE/ARCHIVED      │
└──────────────────────────────────────────┘
职责：全局文件存储的元数据表。file_id 是全局唯一标识。
     所有上传的文件（学生证明材料、公共模板、管理员导入文件）都在这里。
     application_attachment 和 public_attachment_entry 都通过 file_id 引用此表。
```

### 19. `public_attachment_entry` — 公共附件池（E 组）

```
┌──────────────────────────────────────────┐
│        public_attachment_entry           │
│  id (PK)        BIGINT                   │
│  file_id        → file_asset.file_id     │
│  display_name   展示名称                  │
│  description    说明                      │
│  category_code  归属大类                  │
│  scope_type     可见范围 ALL/ROLE/ORG_UNIT│
│  scope_value    范围值 (如 ORG_UNIT→2002) │
│  status         PUBLISHED/DRAFT/OFFLINE  │
│  published_by   FK → iam_user.id         │
│  published_at   发布时间                  │
│  sort_no        排序                      │
└──────────────────────────────────────────┘
职责：管理员发布的公共模板/示例文件。学生申请时可以引用这些文件（selected_source=PUBLIC_POOL）。
     有范围控制（如只在计算机学院可见的模板）。
```

---

## 四、联调时的数据流：一张申请的完整生命周期

```
时间线 ──────────────────────────────────────────────────────────────────►

┌─ 配置阶段 ──────────────────────────────────────────────────────────┐
│ E组: 建 evaluation_category → evaluation_item                       │
│      定义"志愿服务"怎么申请、谁审核、多少分                          │
│ A组: 建 iam_user → org_unit → org_membership                       │
│      → iam_role → iam_permission → iam_role_permission              │
│      → iam_user_role_assignment → iam_scope_rule                    │
│      配置"辅导员刘敏能审核计算机学院所有学生的申请"                   │
└─────────────────────────────────────────────────────────────────────┘
                              ↓
┌─ 申请阶段 (B组) ───────────────────────────────────────────────────┐
│ 1. 学生上传附件 → E组 file_asset 记录文件                            │
│ 2. 学生提交申请 → B组 application_submission (status=DRAFT→SUBMITTED)│
│    ├─ application_fact (每项得分明细)                                │
│    └─ application_attachment (绑定 file_id + 快照)                  │
└─────────────────────────────────────────────────────────────────────┘
                              ↓
┌─ 审核阶段 (C组 + A组权限) ───────────────────────────────────────────┐
│ 3. 审核人查列表 → C组 调 A组四阶段管线:                               │
│    Loader查 iam_scope_rule → Evaluator评估 → Builder构建→            │
│    Translator翻译SQL(org_path LIKE '%/2002/%') → 查 submission      │
│ 4. 审核人操作 → C组 application_review_log 写审计日志                 │
│    B组 application_submission.status 更新 (乐观锁version++)          │
│    B组 application_submission.version 防并发冲突                     │
└─────────────────────────────────────────────────────────────────────┘
                              ↓
┌─ 汇总阶段 (D组) ───────────────────────────────────────────────────┐
│ 5. 管理员触发汇总 → D组 读取:                                        │
│    ├─ application_submission (status=APPROVED) + application_fact   │
│    ├─ MANUAL 手动补录数据                                            │
│    └─ IMPORT 批量导入数据                                            │
│ 6. 生成 final_record (每学生每学年一条)                               │
│    └─ final_component_score (每分项一条，标注 source_type/source_ref_id)│
│ 7. 冻结 → status=CONFIRMED, version++                               │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 五、所有表关联图（ER 关系）

```
                    ┌─────────────────────────────────────────────────────┐
                    │                 GROUP E — 平台元数据                 │
                    │                                                     │
                    │  evaluation_category ──┐                           │
                    │   category_code (PK)   │                           │
                    │         │               │                           │
                    │         │ 1:N           │  category_code            │
                    │         ▼               │  (FK, logical)            │
                    │  evaluation_item       │                           │
                    │   item_code (UK)       │                           │
                    │                        │                            │
                    │  file_asset ◄──────────┼──────────────┐            │
                    │   file_id (UK)         │              │            │
                    │         ▲              │              │            │
                    │         │              │              │            │
                    │  public_attachment_entry│             │            │
                    │   file_id (FK)        │              │            │
                    └──────────┼────────────┼──────────────┼────────────┘
                               │            │              │
        ┌──────────────────────┼────────────┼──────────────┼──────────────┐
        │                      │  GROUP B — 学生申请       │              │
        │                      │            │              │              │
        │  ┌───────────────────┼────────────┼──────────────┼───────────┐  │
        │  │  application_submission         │              │           │  │
        │  │   id (PK)          │            │              │           │  │
        │  │   applicant_user_id┤────────────┼──────────────┼───────┐   │  │
        │  │   org_unit_id      │            │              │       │   │  │
        │  │   category_code ───┼────────────┘              │       │   │  │
        │  │   item_code ───────┼───────────────────────────┘       │   │  │
        │  │   status           │                                    │   │  │
        │  │   version          │                                    │   │  │
        │  └──┬─────┬───────────┘                                    │   │  │
        │     │     │                                                │   │  │
        │     │1:N  │1:N                                             │   │  │
        │     ▼     ▼                                                │   │  │
        │  ┌──────────────┐  ┌──────────────────────┐               │   │  │
        │  │ fact         │  │ attachment           │               │   │  │
        │  │ application_id│ │ application_id(FK)   │               │   │  │
        │  │ score_value  │  │ file_id ─────────────┼───────────────┘   │  │
        │  │ extra_json   │  │ snapshot_* (冗余快照) │                   │  │
        │  └──────────────┘  └──────────────────────┘                   │  │
        │                                                               │  │
        │  GROUP C — 审核流程                                           │  │
        │  ┌──────────────────────┐                                    │  │
        │  │ review_log           │                                    │  │
        │  │  application_id(FK)──┼──► application_submission.id       │  │
        │  │  reviewer_id ────────┼────────────────────────────────┐   │  │
        │  │  action/reason       │                                │   │  │
        │  └──────────────────────┘                                │   │  │
        └──────────────────────────────────────────────────────────┼───┘  │
                                                                   │      │
        ┌──────────────────────────────────────────────────────────┼──────┘
        │                  GROUP A — 身份 & 权限                    │
        │                                                          │
        │  ┌──────────────┐    ┌──────────────────────┐           │
        │  │ iam_user     │◄───│ org_membership       │           │
        │  │  id (PK)     │    │  user_id (FK)        │           │
        │  │  user_no (UK)│    │  org_unit_id (FK) ───┼───────┐   │
        │  │  user_name   │    │  membership_type     │       │   │
        │  │  status      │    └──────────────────────┘       │   │
        │  └──┬───────┬───┘                                    │   │
        │     │       │                                        │   │
        │     │       │  ┌──────────────────────┐             │   │
        │     │       │  │ iam_session          │             │   │
        │     │       │  │  user_id (FK)        │             │   │
        │     │       │  │  token_id (UK)       │             │   │
        │     │       │  └──────────────────────┘             │   │
        │     │       │                                        │   │
        │     │       └──────────────────────┐                 │   │
        │     ▼                              ▼                 │   │
        │  ┌──────────────────────────────────────────┐       │   │
        │  │ iam_user_role_assignment                  │       │   │
        │  │  id (PK)                                 │       │   │
        │  │  user_id (FK) ──► iam_user               │       │   │
        │  │  role_id (FK) ──► iam_role               │       │   │
        │  │  org_unit_id (FK) ──► org_unit            │       │   │
        │  │  status (ACTIVE/INACTIVE/EXPIRED)         │       │   │
        │  └──────────┬───────────────────────────────┘       │   │
        │             │ 1:N                                   │   │
        │             ▼                                       │   │
        │  ┌──────────────────────────────────────────┐       │   │
        │  │ iam_scope_rule                           │       │   │
        │  │  assignment_id (FK) ──► assignment       │       │   │
        │  │  permission_code    ──► iam_permission   │       │   │
        │  │  scope_type / org_unit_id / category / item     │   │
        │  │  expression_json (扩展表达式)             │       │   │
        │  │  priority                                 │       │   │
        │  └──────────────────────────────────────────┘       │   │
        │                                                     │   │
        │  ┌────────────┐   ┌──────────────────────┐         │   │
        │  │ iam_role   │◄──│ iam_role_permission  │         │   │
        │  │ role_code  │   │  role_id (FK)        │         │   │
        │  │ role_scope │   │  permission_id (FK)  │         │   │
        │  └────────────┘   └──────┬───────────────┘         │   │
        │                          │                          │   │
        │                          ▼                          │   │
        │               ┌──────────────────────┐             │   │
        │               │ iam_permission       │             │   │
        │               │  permission_code (UK)│             │   │
        │               │  permission_group    │             │   │
        │               └──────────────────────┘             │   │
        │                                                     │   │
        │  ┌──────────────┐                                   │   │
        │  │ org_unit     │◄──────────────────────────────────┘   │
        │  │  id (PK)     │                                       │
        │  │  parent_id ──┼──► org_unit.id (自引用树)             │
        │  │  path (物化)  │                                       │
        │  └──────────────┘                                       │
        └─────────────────────────────────────────────────────────┘

        ┌─────────────────────────────────────────────────────────┐
        │                  GROUP D — 成绩汇总                      │
        │                                                         │
        │  ┌──────────────────────┐                               │
        │  │ final_record         │                               │
        │  │  id (PK)             │                               │
        │  │  student_user_id ────┼──► iam_user.id                │
        │  │  academic_year       │                               │
        │  │  moral_total         │                               │
        │  │  intellectual_total  │                               │
        │  │  physical_total      │                               │
        │  │  labor_total         │                               │
        │  │  grand_total         │                               │
        │  │  status/version      │                               │
        │  └──────────┬───────────┘                               │
        │             │ 1:N                                       │
        │             ▼                                           │
        │  ┌──────────────────────┐                               │
        │  │ final_component_score│                               │
        │  │  final_record_id(FK) │                               │
        │  │  category_code       │                               │
        │  │  item_code           │                               │
        │  │  score_value         │                               │
        │  │  source_type ────────┼──► APPLICATION / MANUAL / IMPORT│
        │  │  source_ref_id ──────┼──► application_id 或 job_id   │
        │  └──────────────────────┘                               │
        └─────────────────────────────────────────────────────────┘
```

---

## 六、四阶段权限管线的表间联动（A 组核心链路）

这是整个系统最复杂的联调路径，说明 A 组 6 张权限表如何联动：

```
请求: GET /api/review/applications?status=SUBMITTED
JWT token → user_id=1010 (刘敏)

阶段 0: 加载上下文
─────────────────────────────────────────────────────────────
SELECT u.* FROM iam_user u WHERE u.id = 1010
→ 用户: 刘敏, T20260001

SELECT r.* FROM iam_role r
  JOIN iam_user_role_assignment a ON a.role_id = r.id
WHERE a.user_id = 1010 AND a.status = 'ACTIVE'
→ 角色: [COUNSELOR]

SELECT p.permission_code FROM iam_permission p
  JOIN iam_role_permission rp ON rp.permission_id = p.id
  JOIN iam_role r ON rp.role_id = r.id
  JOIN iam_user_role_assignment a ON a.role_id = r.id
WHERE a.user_id = 1010 AND a.status = 'ACTIVE'
→ 权限: [manage.dashboard.view, manage.review.view]

阶段 1: 加载范围规则
─────────────────────────────────────────────────────────────
SELECT sr.* FROM iam_scope_rule sr
  JOIN iam_user_role_assignment a ON sr.assignment_id = a.id
WHERE a.user_id = 1010
  AND a.status = 'ACTIVE'
  AND sr.status = 'ACTIVE'
  AND sr.permission_code = 'manage.review.view'
→ scope_type=ORG_SUBTREE, org_unit_id=2002, priority=80

阶段 2: 构建范围谓词
─────────────────────────────────────────────────────────────
ApplicationScopePredicate {
  granted: true,
  clauses: [{
    scopeType: "ORG_SUBTREE",
    orgSubtreeRootId: 2002
  }]
}

阶段 3: 翻译为 SQL
─────────────────────────────────────────────────────────────
SELECT ... FROM (
  SELECT app.*, u.user_name, u.user_no, o1.unit_name,
    CONCAT('/', COALESCE(o5.id,''), '/', COALESCE(o4.id,''), '/',
           COALESCE(o3.id,''), '/', COALESCE(o2.id,''), '/',
           o1.id, '/') AS org_path
  FROM application_submission app
  LEFT JOIN iam_user u ON app.applicant_user_id = u.id
  LEFT JOIN org_unit o1 ON app.org_unit_id = o1.id
  LEFT JOIN org_unit o2 ON o1.parent_id = o2.id
  LEFT JOIN org_unit o3 ON o2.parent_id = o3.id
  LEFT JOIN org_unit o4 ON o3.parent_id = o4.id
  LEFT JOIN org_unit o5 ON o4.parent_id = o5.id
) t
WHERE (org_path LIKE '%/2002/%')    ← A 组范围规则翻译
  AND t.status = 'SUBMITTED'         ← C 组业务过滤
ORDER BY t.submitted_at DESC

阶段 4: 执行 → 返回结果
```

---

## 七、表间关系速查表

| 从表 | 字段 | 到表 | 用途 |
|------|------|------|------|
| `org_unit` | `parent_id` | `org_unit.id` | 组织树自引用（学校→学院→年级→班级） |
| `org_membership` | `user_id` | `iam_user.id` | 用户属于哪些组织 |
| `org_membership` | `org_unit_id` | `org_unit.id` | 组织有哪些成员 |
| `iam_user_role_assignment` | `user_id` | `iam_user.id` | 用户被分配的角色 |
| `iam_user_role_assignment` | `role_id` | `iam_role.id` | 角色分配给了谁 |
| `iam_user_role_assignment` | `org_unit_id` | `org_unit.id` | 角色在哪个组织范围内生效 |
| `iam_role_permission` | `role_id` | `iam_role.id` | 角色包含哪些权限 |
| `iam_role_permission` | `permission_id` | `iam_permission.id` | 权限属于哪些角色 |
| `iam_scope_rule` | `assignment_id` | `iam_user_role_assignment.id` | 角色分配的数据范围 |
| `iam_scope_rule` | `org_unit_id` | `org_unit.id` | 范围限定的组织节点 |
| `iam_session` | `user_id` | `iam_user.id` | 用户的登录会话 |
| `application_submission` | `applicant_user_id` | `iam_user.id` | 申请人是哪个用户 |
| `application_submission` | `org_unit_id` | `org_unit.id` | 申请来自哪个组织 |
| `application_submission` | `category_code` | `evaluation_category.category_code` | 申请属于哪个大类 |
| `application_submission` | `item_code` | `evaluation_item.item_code` | 申请属于哪个子项 |
| `application_fact` | `application_id` | `application_submission.id` | 申请得分事实 |
| `application_attachment` | `application_id` | `application_submission.id` | 申请附件绑定 |
| `application_attachment` | `file_id` | `file_asset.file_id` | 附件文件引用 |
| `application_review_log` | `application_id` | `application_submission.id` | 审核哪条申请 |
| `application_review_log` | `reviewer_id` | `iam_user.id` | 谁审核的 |
| `final_record` | `student_user_id` | `iam_user.id` | 谁的成绩单 |
| `final_component_score` | `final_record_id` | `final_record.id` | 成绩单的分项 |
| `final_component_score` | `source_ref_id` | `application_submission.id` | 分项来源（当source_type=APPLICATION） |
| `public_attachment_entry` | `file_id` | `file_asset.file_id` | 公共附件文件引用 |
| `public_attachment_entry` | `published_by` | `iam_user.id` | 谁发布的 |

---

## 八、设计总结

**为什么是 19 张表而不是 5 张？**

1. **RBAC 最小粒度** (A 组 5 张权限表)：用户 → 角色 → 权限 的经典模型 + 组织范围 + 数据范围规则。如果只建一张 `users` 表加 `role` 字段，永远无法实现"班长只能看自己班、辅导员能看整个学院"这种精细化的范围隔离。

2. **申请与事实分离** (B 组 submission + fact)：申请表头记录流程状态，事实表记录得分细节。一个申请可能产生多条事实，一个最终成绩可能来自多个申请+导入+手动补录。

3. **附件快照冗余** (B 组 attachment.snapshot_*)：审核人需要看到"提交时的文件"，即使后来文件被更新或删除。这是法律合规要求。

4. **审核轨迹独立** (C 组 review_log)：审核不是改一个 status 字段就完事——谁在什么时间做了什么决定、理由是什么，全部可审计。

5. **最终成绩溯源** (D 组 component_score.source_type/source_ref_id)：每一分都能追溯到来源——是申请(21001)、手动补录还是批量导入。满足高校"分数可解释"的要求。

6. **业务规则配置化** (E 组 category + item)：大类、子项、申请模式、审核模式、计分模式、封顶规则全是数据驱动的，增删子项不需要改代码。

**核心设计模式：**
- **RBAC**（基于角色的访问控制）：user → role → permission
- **ABAC 扩展**（基于属性的访问控制）：scope_rule 引入 org_unit/category/item 多维范围
- **审计日志表**：review_log 完整记录审核操作
- **物化路径**：org_unit.path 加速树查询
- **乐观锁**：submission.version / final_record.version 防并发冲突
- **快照模式**：attachment 冗余文件快照保证历史不可变性
