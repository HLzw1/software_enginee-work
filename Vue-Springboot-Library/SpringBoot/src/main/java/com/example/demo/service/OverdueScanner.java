package com.example.demo.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.example.demo.entity.BookWithUser;
import com.example.demo.entity.User;
import com.example.demo.mapper.BookWithUserMapper;
import com.example.demo.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

@Component
public class OverdueScanner {
    @Autowired
    BookWithUserMapper bookWithUserMapper;
    @Autowired
    UserMapper userMapper;

    // 默认每 5 秒扫描一次（开发环境便于快速反馈），生产可调为更长间隔或每天一次
    @Scheduled(fixedDelayString = "${app.overdue.scan-ms:5000}")
    public void scanAndMarkOverdue() {
        Date now = new Date();
        // 找到未处理且截止时间早于现在的记录
        List<BookWithUser> list = bookWithUserMapper.selectList(Wrappers.<BookWithUser>lambdaQuery()
                .eq(BookWithUser::getOverdueFlag, 0)
                .isNotNull(BookWithUser::getDeadtime)
                .lt(BookWithUser::getDeadtime, now));
        if (list == null || list.isEmpty())
            return;
        for (BookWithUser rec : list) {
            Integer userId = rec.getId();
            if (userId == null)
                continue;
            User existed = userMapper.selectById(userId);
            Integer cnt = existed == null || existed.getOverdueCount() == null ? 0 : existed.getOverdueCount();
            cnt = cnt + 1;
            User u = new User();
            u.setId(userId);
            u.setOverdueCount(cnt);
            if (cnt > 2) {
                u.setBlacklisted(1);
            }
            userMapper.updateById(u);
            // 标记为已处理，避免重复计数
            UpdateWrapper<BookWithUser> uw = new UpdateWrapper<>();
            uw.eq("id", rec.getId()).eq("isbn", rec.getIsbn()).set("overdue_flag", 1);
            bookWithUserMapper.update(null, uw);
        }
    }
}
