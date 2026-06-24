package com.govai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    @JsonIgnore
    private String password;

    private String phone;

    private String realName;

    private String avatarUrl;

    private String major;

    private String education;

    private String politicalStatus;

    private String englishLevel;

    private Integer grassrootsExp;

    private String targetCity;

    private String targetCategory;

    private String role;

    private Integer enabled;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
