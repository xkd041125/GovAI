package com.govai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("position")
public class Position {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer year;

    private String positionName;

    private String department;

    private String city;

    private String category;

    private String majorRequirement;

    private String educationRequirement;

    private String politicalRequirement;

    private String englishRequirement;

    private Integer grassrootsRequired;

    private Integer recruitNum;

    private String description;

    private String remark;

    private Integer isActive;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
