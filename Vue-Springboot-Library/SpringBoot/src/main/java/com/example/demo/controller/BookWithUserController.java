package com.example.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.commom.Result;
import com.example.demo.entity.BookWithUser;
import com.example.demo.mapper.BookWithUserMapper;
import com.example.demo.utils.TokenUtils;
import com.example.demo.entity.User;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/bookwithuser")
public class BookWithUserController {
    @Resource
    BookWithUserMapper BookWithUserMapper;
    @Resource
    com.example.demo.mapper.UserMapper userMapper;
    //
    // @PostMapping
    // public Result<?> save(@RequestBody Book Book){
    // BookMapper.insert(Book);
    // return Result.success();
    // }

    // // 批量删除
    // @PostMapping("/deleteBatch")
    // public Result<?> deleteBatch(@RequestBody List<Integer> ids){
    // BookMapper.deleteBatchIds(ids);
    // return Result.success();
    // }
    // @PutMapping
    // public Result<?> update(@RequestBody Book Book){
    // BookMapper.updateById(Book);
    // return Result.success();
    // }
    // @DeleteMapping("/{id}")
    // public Result<?> delete(@PathVariable Long id){
    // BookMapper.deleteById(id);
    // return Result.success();
    // }
    @PostMapping("/insertNew")
    public Result<?> insertNew(@RequestBody BookWithUser BookWithUser) {
        BookWithUserMapper.insert(BookWithUser);
        return Result.success();
    }

    @PostMapping
    public Result<?> update(@RequestBody Map<String, Object> payload) {
        String isbn = (String) payload.get("isbn");
        Integer id = null;
        if (payload.get("id") != null) {
            id = Integer.valueOf(String.valueOf(payload.get("id")));
        }
        if (isbn == null || id == null) {
            return Result.error("-1", "缺少 isbn 或 id");
        }
        UpdateWrapper<BookWithUser> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("isbn", isbn).eq("id", id);
        BookWithUser bwu = new BookWithUser();
        if (payload.get("bookName") != null)
            bwu.setBookName((String) payload.get("bookName"));
        if (payload.get("nickName") != null)
            bwu.setNickName((String) payload.get("nickName"));
        if (payload.get("prolong") != null)
            bwu.setProlong(Integer.valueOf(String.valueOf(payload.get("prolong"))));
        if (payload.get("lendtime") != null) {
            try {
                java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                bwu.setLendtime(fmt.parse(String.valueOf(payload.get("lendtime"))));
            } catch (Exception ignored) {
            }
        }
        if (payload.get("deadtime") != null) {
            try {
                java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                bwu.setDeadtime(fmt.parse(String.valueOf(payload.get("deadtime"))));
            } catch (Exception ignored) {
            }
        }
        BookWithUserMapper.update(bwu, updateWrapper);
        return Result.success();
    }

    // 删除一条记录
    @PostMapping("/deleteRecord")
    public Result<?> deleteRecord(@RequestBody BookWithUser bookWithUser) {
        Map<String, Object> map = new HashMap<>();
        map.put("isbn", bookWithUser.getIsbn());
        map.put("id", bookWithUser.getId());
        // 在删除前检查是否逾期，若逾期则增加用户逾期次数并在必要时拉黑
        BookWithUser existing = BookWithUserMapper.selectOne(Wrappers.<BookWithUser>lambdaQuery()
                .eq(BookWithUser::getIsbn, bookWithUser.getIsbn()).eq(BookWithUser::getId, bookWithUser.getId()));
        if (existing != null && existing.getDeadtime() != null) {
            java.util.Date now = new java.util.Date();
            if (existing.getDeadtime().before(now)) {
                // 原子性更新 overdue_flag: 只有当 overdue_flag == 0 时将其设为 1 并返回受影响行数
                com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<BookWithUser> uw = new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
                uw.eq("isbn", existing.getIsbn()).eq("id", existing.getId()).eq("overdue_flag", 0).set("overdue_flag",
                        1);
                int affected = BookWithUserMapper.update(null, uw);
                if (affected > 0) {
                    Integer userId = existing.getId();
                    com.example.demo.entity.User user = userMapper.selectById(userId);
                    if (user != null) {
                        Integer cnt = user.getOverdueCount() == null ? 0 : user.getOverdueCount();
                        cnt = cnt + 1;
                        com.example.demo.entity.User u = new com.example.demo.entity.User();
                        u.setId(userId);
                        u.setOverdueCount(cnt);
                        if (cnt > 2) {
                            u.setBlacklisted(1);
                        }
                        userMapper.updateById(u);
                    }
                }
            }
        }
        BookWithUserMapper.deleteByMap(map);
        return Result.success();
    }

    @PostMapping("/deleteRecords")
    public Result<?> deleteRecords(@RequestBody List<BookWithUser> BookWithUsers) {
        int len = BookWithUsers.size();
        for (int i = 0; i < len; i++) {
            BookWithUser curRecord = BookWithUsers.get(i);
            Map<String, Object> map = new HashMap<>();
            map.put("isbn", curRecord.getIsbn());
            map.put("id", curRecord.getId());
            BookWithUserMapper.deleteByMap(map);
        }
        return Result.success();
    }

    @GetMapping
    public Result<?> findPage(@RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(defaultValue = "") String search1,
            @RequestParam(defaultValue = "") String search2,
            @RequestParam(defaultValue = "") String search3) {
        LambdaQueryWrapper<BookWithUser> wrappers = Wrappers.<BookWithUser>lambdaQuery();
        if (StringUtils.isNotBlank(search1)) {
            wrappers.like(BookWithUser::getIsbn, search1);
        }
        if (StringUtils.isNotBlank(search2)) {
            wrappers.like(BookWithUser::getBookName, search2);
        }
        // enforce that non-admin users only see their own borrow entries
        User cur = TokenUtils.getUser();
        if (cur == null) {
            return Result.error("-1", "未登录");
        }
        if (cur.getRole() != null && cur.getRole() == 1) {
            if (StringUtils.isNotBlank(search3)) {
                wrappers.like(BookWithUser::getId, search3);
            }
        } else {
            // non-admin: only show own records
            wrappers.eq(BookWithUser::getId, cur.getId());
        }

        Page<BookWithUser> BookPage = BookWithUserMapper.selectPage(new Page<>(pageNum, pageSize), wrappers);
        return Result.success(BookPage);
    }
}
