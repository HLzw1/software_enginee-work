-- Add overdue_flag to bookwithuser to mark whether overdue has been processed
ALTER TABLE `bookwithuser` 
  ADD COLUMN `overdue_flag` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已处理逾期(0未处理,1已处理)';
