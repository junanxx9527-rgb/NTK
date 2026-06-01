-- 用户密码哈希列（BCrypt，60 字符）。可空：历史用户在接入实名权威源前可能尚无口令。
ALTER TABLE app_user ADD COLUMN password_hash varchar(100);

COMMENT ON COLUMN app_user.password_hash IS 'BCrypt 口令哈希；NULL 表示该账号尚未设置口令，不可登录';
