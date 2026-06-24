package com.govai.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "面试题目生成请求")
public class InterviewQuestionRequest {

    @NotBlank(message = "岗位类别不能为空")
    @Schema(description = "岗位类别", example = "综合管理", required = true)
    private String positionCategory;
}
