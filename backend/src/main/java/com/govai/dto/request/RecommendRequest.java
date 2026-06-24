package com.govai.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RecommendRequest {

    @Size(max = 50, message = "专业名称长度不能超过50个字符")
    private String major;

    @Size(max = 20, message = "学历长度不能超过20个字符")
    private String education;

    @Size(max = 20, message = "政治面貌长度不能超过20个字符")
    private String politicalStatus;

    @Size(max = 20, message = "英语等级长度不能超过20个字符")
    private String englishLevel;

    @Size(max = 50, message = "目标城市长度不能超过50个字符")
    private String targetCity;

    @Size(max = 50, message = "目标类别长度不能超过50个字符")
    private String targetCategory;
}
