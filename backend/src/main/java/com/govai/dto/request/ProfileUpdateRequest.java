package com.govai.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ProfileUpdateRequest {

    @Size(max = 50, message = "专业名称长度不超过50个字符")
    private String major;

    @Size(max = 20, message = "学历长度不超过20个字符")
    private String education;

    @Size(max = 20, message = "政治面貌长度不超过20个字符")
    private String politicalStatus;

    @Size(max = 20, message = "英语水平长度不超过20个字符")
    private String englishLevel;

    @Size(max = 50, message = "目标城市长度不超过50个字符")
    private String targetCity;

    @Size(max = 50, message = "岗位类别长度不超过50个字符")
    private String targetCategory;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确（需为11位）")
    private String phone;

    @Size(max = 50, message = "真实姓名长度不超过50个字符")
    private String realName;

    @Size(max = 255, message = "头像URL长度不超过255个字符")
    private String avatarUrl;
}
