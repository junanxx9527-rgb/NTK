-- 开发种子数据：南山大学 / 计算机学院 / 软件2301·2302 + 典型用户
-- 可重复执行前先清空（按依赖逆序）
TRUNCATE audit_log, review_task, authority_grant, enrollment, user_tag, app_user, org_node RESTART IDENTITY CASCADE;

DO $$
DECLARE
  school bigint; college bigint; c2301 bigint; c2302 bigint;
  principal bigint; dean bigint; teacher bigint; monitor bigint; student bigint;
BEGIN
  INSERT INTO org_node(type,name,parent_id,path) VALUES('SCHOOL','南山大学',NULL,'tmp') RETURNING id INTO school;
  UPDATE org_node SET path = school::text::ltree WHERE id=school;

  INSERT INTO org_node(type,name,parent_id,path) VALUES('COLLEGE','计算机学院',school,'tmp') RETURNING id INTO college;
  UPDATE org_node SET path = (school::text||'.'||college::text)::ltree WHERE id=college;

  INSERT INTO org_node(type,name,parent_id,path) VALUES('CLASS','软件2301班',college,'tmp') RETURNING id INTO c2301;
  UPDATE org_node SET path = (school::text||'.'||college::text||'.'||c2301::text)::ltree WHERE id=c2301;

  INSERT INTO org_node(type,name,parent_id,path) VALUES('CLASS','软件2302班',college,'tmp') RETURNING id INTO c2302;
  UPDATE org_node SET path = (school::text||'.'||college::text||'.'||c2302::text)::ltree WHERE id=c2302;

  INSERT INTO app_user(real_name,user_no,verified,school_id,college_id,class_id,home_org_id,lifecycle)
    VALUES('赵正华','P0001',true,school,NULL,NULL,school,'ACTIVE') RETURNING id INTO principal;
  INSERT INTO app_user(real_name,user_no,verified,school_id,college_id,class_id,home_org_id,lifecycle)
    VALUES('周维','T0001',true,school,college,NULL,college,'ACTIVE') RETURNING id INTO dean;
  INSERT INTO app_user(real_name,user_no,verified,school_id,college_id,class_id,home_org_id,lifecycle)
    VALUES('陈明','T0002',true,school,college,NULL,college,'ACTIVE') RETURNING id INTO teacher;
  INSERT INTO app_user(real_name,user_no,verified,school_id,college_id,class_id,home_org_id,lifecycle)
    VALUES('林知微','2023110258',true,school,college,c2301,c2301,'ACTIVE') RETURNING id INTO student;
  INSERT INTO app_user(real_name,user_no,verified,school_id,college_id,class_id,home_org_id,lifecycle)
    VALUES('高远','2023110201',true,school,college,c2301,c2301,'ACTIVE') RETURNING id INTO monitor;

  -- 演示账号初始口令：BCrypt("campus123")；生产应由实名权威源导入各账号自己的哈希
  UPDATE app_user SET password_hash = '$2a$10$jhMzSk162xAtSKiWPIq/6.CnchWbFvYvMGOedEbw8/9MuVVRTE7Cu';

  INSERT INTO user_tag(user_id,tag_key,source) VALUES
    (student,'LEAGUE_MEMBER','seed'),(student,'PARTY_ACTIVIST','seed'),
    (monitor,'LEAGUE_MEMBER','seed'),
    (dean,'ROLE_TEACHER','seed'),(teacher,'ROLE_TEACHER','seed');

  INSERT INTO enrollment(student_id,teacher_id,subject,class_id,term) VALUES
    (student,teacher,'数据结构',c2301,'2026S'),
    (monitor,teacher,'数据结构',c2301,'2026S');

  -- 校长根授权：全校 + 全类别，ACTIVE（granted_by NULL = 顶级）
  INSERT INTO authority_grant(grantee_id,level,scope_org_id,scope_categories,granted_by,status)
    VALUES(principal,1,school,ARRAY['活动','竞赛','教务通知','党务','团务','公务'],NULL,'ACTIVE');

  RAISE NOTICE 'SEED ids: school=% college=% c2301=% c2302=% principal=% dean=% teacher=% student=% monitor=%',
    school,college,c2301,c2302,principal,dean,teacher,student,monitor;
END $$;

SELECT id, real_name, user_no FROM app_user ORDER BY id;
