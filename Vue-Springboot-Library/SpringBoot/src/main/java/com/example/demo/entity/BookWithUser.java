package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;

import java.util.Date;

@TableName("bookwithuser")
@Data
public class BookWithUser {
    private Integer id;
    private String isbn;
    private String bookName;
    private String nickName;
    @JsonFormat(locale = "zh", timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lendtime;
    @JsonFormat(locale = "zh", timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deadtime;
    private Integer prolong;
    // 是否已处理逾期（0 未处理，1 已处理）
    @TableField("overdue_flag")
    private Integer overdueFlag;
}
