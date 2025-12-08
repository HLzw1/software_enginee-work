package com.example.demo.controller;

import com.example.demo.service.OverdueScanner;
import com.example.demo.commom.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import javax.annotation.Resource;

@RestController
@RequestMapping("/admin")
public class AdminController {
    @Resource
    OverdueScanner overdueScanner;

    @PostMapping("/triggerOverdueScan")
    public Result<?> trigger() {
        overdueScanner.scanAndMarkOverdue();
        return Result.success();
    }

    @GetMapping("/triggerOverdueScan")
    public Result<?> triggerGet() {
        overdueScanner.scanAndMarkOverdue();
        return Result.success();
    }
}
