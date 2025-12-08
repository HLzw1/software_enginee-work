-- migrations_add_stock_and_blacklist.sql
-- Add `stock` to `book` and `overdue_count`, `blacklisted` to `user`.
-- 请在执行前备份数据库。

-- 添加库存字段到 book 表
ALTER TABLE `book`
  ADD COLUMN `stock` INT DEFAULT 0 COMMENT '库存';

-- 添加逾期次数到 user 表
ALTER TABLE `user`
  ADD COLUMN `overdue_count` INT DEFAULT 0 COMMENT '逾期次数';

-- 添加黑名单标志到 user 表（0 否，1 是）
ALTER TABLE `user`
  ADD COLUMN `blacklisted` TINYINT(1) DEFAULT 0 COMMENT '黑名单(0否,1是)';

-- 回滚语句（如需回滚，请按顺序执行）
-- ALTER TABLE `user` DROP COLUMN `blacklisted`;
-- ALTER TABLE `user` DROP COLUMN `overdue_count`;
-- ALTER TABLE `book` DROP COLUMN `stock`;

-- 说明：
-- 1) 字段命名使用下划线（snake_case），MyBatis-Plus 的驼峰映射会自动把 `overdueCount` 映射到 `overdue_count`。
-- 2) 新增字段使用默认值 0，避免应用插入/更新时因缺失字段导致的问题。
-- 3) 执行完成后请重新启动后端服务使实体与 DB 同步生效。
