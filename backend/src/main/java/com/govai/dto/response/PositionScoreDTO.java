package com.govai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PositionScoreDTO {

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

    /* ---- 推荐额外字段 ---- */

    private Double ratio;

    private Integer score;

    private Boolean eligible;

    private String risk;

    private List<String> reasons;
}
