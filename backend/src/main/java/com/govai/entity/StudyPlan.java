package com.govai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 学习计划实体
 */
@Data
@TableName("study_plan")
public class StudyPlan {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID */
    private Long userId;

    /** 计划日期 */
    private LocalDate planDate;

    /** 计划标题 */
    private String title;

    /** 计划类型：行测/申论/面试/政策学习/综合复习 */
    private String type;

    /** 计划内容 */
    private String content;

    /** 目标完成量（如：50题） */
    private String target;

    /** 实际完成量 */
    private String actual;

    /** 完成状态：PENDING/IN_PROGRESS/COMPLETED */
    private String status;

    /** 备注 */
    private String note;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
