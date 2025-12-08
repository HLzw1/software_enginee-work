package com.example.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.commom.Result;
import com.example.demo.entity.Book;
import com.example.demo.entity.LendRecord;
import com.example.demo.entity.BookWithUser;
import com.example.demo.entity.User;
import com.example.demo.mapper.BookMapper;
import com.example.demo.mapper.LendRecordMapper;
import com.example.demo.mapper.BookWithUserMapper;
import com.example.demo.mapper.UserMapper;
import com.example.demo.utils.TokenUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;

@RestController
@RequestMapping("/book")
public class BookController {
    @Resource
    BookMapper BookMapper;
    @Resource
    UserMapper userMapper;
    @Resource
    LendRecordMapper lendRecordMapper;
    @Resource
    BookWithUserMapper bookWithUserMapper;

    @PostMapping
    public Result<?> save(@RequestBody Book Book) {
        BookMapper.insert(Book);
        return Result.success();
    }

    // 管理员入库功能：已由“修改”界面中的库存字段变更覆盖，原 addStock 接口已移除

    @PutMapping
    public Result<?> update(@RequestBody Book Book) {
        // 普通更新：直接按前端传入字段更新。还书场景使用专门的 `/book/return` 接口处理库存、借阅记录与逾期逻辑。
        BookMapper.updateById(Book);
        return Result.success();
    }

    // 统一的借书接口：检查用户黑名单和库存，更新库存，插入借阅记录与用户借书表
    @PostMapping("/borrow")
    public Result<?> borrowBook(@RequestBody LendRecord lendRequest) {
        // Prefer token-authenticated user. Ignore or validate request.readerId to
        // prevent impersonation.
        User cur = TokenUtils.getUser();
        if (cur == null) {
            return Result.error("-1", "未登录");
        }
        Integer readerId = cur.getId();
        // If caller sent a readerId that doesn't match token, treat as invalid (avoid
        // impersonation)
        if (lendRequest.getReaderId() != null && !lendRequest.getReaderId().equals(readerId)) {
            return Result.error("-1", "请求中的 readerId 与 token 不匹配");
        }
        // always use token user
        lendRequest.setReaderId(readerId);
        User user = cur;
        if (user.getBlacklisted() != null && user.getBlacklisted() == 1) {
            return Result.error("-1", "用户在黑名单中，无法借阅");
        }
        // 查找图书
        Book db = null;
        if (lendRequest.getIsbn() != null) {
            db = BookMapper.selectOne(Wrappers.<Book>lambdaQuery().eq(Book::getIsbn, lendRequest.getIsbn()));
        }
        if (db == null && lendRequest.getBookname() != null) {
            db = BookMapper.selectOne(Wrappers.<Book>lambdaQuery().eq(Book::getName, lendRequest.getBookname()));
        }
        if (db == null) {
            return Result.error("-1", "图书不存在");
        }
        Integer stock = db.getStock() == null ? 0 : db.getStock();
        if (stock <= 0) {
            return Result.error("-1", "库存不足，无法借阅");
        }
        // 减库存并标记为已借阅
        db.setStock(stock - 1);
        db.setStatus("0");
        db.setBorrownum(db.getBorrownum() == null ? 1 : db.getBorrownum() + 1);
        BookMapper.updateById(db);

        // 插入 lend record
        lendRequest.setLendTime(new java.util.Date());
        lendRequest.setStatus("0");
        // 记录读者姓名到借阅记录
        lendRequest.setNickName(user.getUsername());
        lendRecordMapper.insert(lendRequest);

        // 插入 bookwithuser 用于前端显示
        BookWithUser bwu = new BookWithUser();
        bwu.setId(readerId);
        bwu.setIsbn(db.getIsbn());
        bwu.setBookName(db.getName());
        bwu.setNickName(user.getUsername());
        bwu.setLendtime(new java.util.Date());
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.add(java.util.Calendar.DATE, 30);
        bwu.setDeadtime(cal.getTime());
        bwu.setProlong(1);
        bookWithUserMapper.insert(bwu);

        return Result.success();
    }

    // 读者归还：后端以 token 用户为准，按最近未归还的 lend_record 更新为已归还，增加库存并删除 bookwithuser 记录
    @PostMapping("/return")
    public Result<?> returnBook(@RequestBody Map<String, Object> body) {
        User cur = TokenUtils.getUser();
        if (cur == null) {
            return Result.error("-1", "未登录");
        }
        String isbn = (String) body.get("isbn");
        if (isbn == null) {
            return Result.error("-1", "缺少 isbn");
        }
        // 找到图书并增加库存
        Book db = BookMapper.selectOne(Wrappers.<Book>lambdaQuery().eq(Book::getIsbn, isbn));
        if (db == null) {
            return Result.error("-1", "图书不存在");
        }
        Integer stock = db.getStock() == null ? 0 : db.getStock();
        db.setStock(stock + 1);
        db.setStatus("1");
        BookMapper.updateById(db);

        // 找到最近一条未归还的 lend_record
        LendRecord lr = lendRecordMapper.selectOne(Wrappers.<LendRecord>lambdaQuery()
                .eq(LendRecord::getIsbn, isbn)
                .eq(LendRecord::getReaderId, cur.getId())
                .eq(LendRecord::getStatus, "0")
                .orderByDesc(LendRecord::getLendTime));
        if (lr != null) {
            LendRecord update = new LendRecord();
            update.setReturnTime(new java.util.Date());
            update.setStatus("1");
            UpdateWrapper<LendRecord> uw = new UpdateWrapper<>();
            uw.eq("isbn", isbn).eq("reader_id", cur.getId()).eq("borrownum", lr.getBorrownum());
            lendRecordMapper.update(update, uw);
        }

        // 删除 bookwithuser 记录
        // 先读取以便判定是否逾期，逾期则增加用户逾期计数并依据阈值拉黑用户
        BookWithUser existing = bookWithUserMapper.selectOne(Wrappers.<BookWithUser>lambdaQuery()
                .eq(BookWithUser::getIsbn, isbn)
                .eq(BookWithUser::getId, cur.getId()));
        if (existing != null) {
            java.util.Date dead = existing.getDeadtime();
            if (dead != null) {
                java.util.Date now = new java.util.Date();
                if (now.after(dead)) {
                    // 尝试原子地将 overdue_flag 从 0 -> 1，仅当之前为 0 时才会返回受影响行数 > 0
                    com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<BookWithUser> uw = new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<>();
                    uw.eq("isbn", isbn).eq("id", cur.getId()).eq("overdue_flag", 0).set("overdue_flag", 1);
                    int updated = bookWithUserMapper.update(null, uw);
                    if (updated > 0) {
                        Integer userId = cur.getId();
                        User existed = userMapper.selectById(userId);
                        Integer cnt = existed == null || existed.getOverdueCount() == null ? 0
                                : existed.getOverdueCount();
                        cnt = cnt + 1;
                        User u = new User();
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
        Map<String, Object> map = new HashMap<>();
        map.put("isbn", isbn);
        map.put("id", cur.getId());
        bookWithUserMapper.deleteByMap(map);

        return Result.success();
    }

    // 批量删除
    @PostMapping("/deleteBatch")
    public Result<?> deleteBatch(@RequestBody List<Integer> ids) {
        BookMapper.deleteBatchIds(ids);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<?> delete(@PathVariable Long id) {
        BookMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping
    public Result<?> findPage(@RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(defaultValue = "") String search1,
            @RequestParam(defaultValue = "") String search2,
            @RequestParam(defaultValue = "") String search3) {
        LambdaQueryWrapper<Book> wrappers = Wrappers.<Book>lambdaQuery();
        if (StringUtils.isNotBlank(search1)) {
            wrappers.like(Book::getIsbn, search1);
        }
        if (StringUtils.isNotBlank(search2)) {
            wrappers.like(Book::getName, search2);
        }
        if (StringUtils.isNotBlank(search3)) {
            wrappers.like(Book::getAuthor, search3);
        }
        Page<Book> BookPage = BookMapper.selectPage(new Page<>(pageNum, pageSize), wrappers);
        return Result.success(BookPage);
    }
}
