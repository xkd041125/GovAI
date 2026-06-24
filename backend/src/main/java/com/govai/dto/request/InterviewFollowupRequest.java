package com.govai.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "面试追问请求")
public class InterviewFollowupRequest {

    @NotBlank(message = "题目不能为空")
    @Schema(description = "原面试题目", required = true)
    private String question;

    @NotBlank(message = "回答不能为空")
    @Schema(description = "用户回答", required = true)
    private String answer;

    @Schema(description = "上一轮评分")
    private Integer previousScore;

    @Schema(description = "岗位类别")
    private String positionCategory;
}
