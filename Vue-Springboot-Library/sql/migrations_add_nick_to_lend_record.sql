-- Add nick_name column to lend_record for storing reader name
ALTER TABLE `lend_record` 
  ADD COLUMN `nick_name` varchar(255) NULL DEFAULT NULL COMMENT '读者姓名' AFTER `bookname`;
