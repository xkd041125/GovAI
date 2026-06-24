package com.govai.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "管理后台概览")
public class AdminSummaryDTO {

    @Schema(description = "岗位数量")
    private long positionCount;

    @Schema(description = "政策文档数量")
    private long policyCount;

    @Schema(description = "题目数量")
    private long questionCount;

    @Schema(description = "用户数量")
    private long userCount;

    @Schema(description = "已向量化文档数量")
    private long vectorizedCount;

    @Schema(description = "最后导入时间")
    private String lastImportTime;
}
