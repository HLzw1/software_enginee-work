-- Change primary key of bookwithuser to (id, isbn) so multiple users can borrow same book
ALTER TABLE `bookwithuser` DROP PRIMARY KEY, ADD PRIMARY KEY (`id`,`isbn`);