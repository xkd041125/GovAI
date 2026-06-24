package com.govai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("policy_document")
public class PolicyDocument {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String content;

    private String source;

    private LocalDateTime publishTime;

    private String category;

    private String vectorStatus;

    private Integer chunkCount;

    private String fileUrl;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
