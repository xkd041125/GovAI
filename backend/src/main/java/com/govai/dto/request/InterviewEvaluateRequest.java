package com.govai.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "面试评分请求")
public class InterviewEvaluateRequest {

    @NotBlank(message = "题目不能为空")
    @Schema(description = "面试题目", required = true)
    private String question;

    @NotBlank(message = "回答不能为空")
    @Schema(description = "用户回答", required = true)
    private String answer;

    @Schema(description = "岗位类别", example = "综合管理")
    private String positionCategory;
}
