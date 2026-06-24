package com.govai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wrong_question")
public class WrongQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long questionId;

    private Integer wrongCount;

    private Integer correctCount;

    private LocalDateTime lastWrongTime;

    private LocalDateTime lastCorrectTime;

    private String note;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 关联的题目信息（MyBatis 关联查询填充） */
    @TableField(exist = false)
    private Question question;
}
