package com.govai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("interview_record")
public class InterviewRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String positionCategory;

    private String question;

    private String answer;

    private String followup;

    private String followupAnswer;

    private BigDecimal score;

    private String dimensions;

    private String report;

    private Integer durationSec;

    private LocalDateTime createTime;
}
