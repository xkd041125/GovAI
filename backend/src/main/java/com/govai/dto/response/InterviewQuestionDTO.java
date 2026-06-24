package com.govai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "面试题目")
public class InterviewQuestionDTO {

    @Schema(description = "岗位名称/类别")
    private String positionName;

    @Schema(description = "面试题目")
    private String question;

    @Schema(description = "答题提示列表")
    private List<String> tips;
}
