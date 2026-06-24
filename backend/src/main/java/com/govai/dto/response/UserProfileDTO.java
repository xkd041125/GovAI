package com.govai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileDTO {

    private Long id;
    private String username;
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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
