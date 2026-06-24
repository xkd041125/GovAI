package com.govai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "面试评分结果")
public class InterviewResultDTO {

    @Schema(description = "岗位名称/类别")
    private String positionName;

    @Schema(description = "面试题目")
    private String question;

    @Schema(description = "总分")
    private Integer score;

    @Schema(description = "各维度得分")
    private Map<String, Integer> dimensions;

    @Schema(description = "追问问题")
    private String followUp;

    @Schema(description = "评估报告")
    private String report;
}
