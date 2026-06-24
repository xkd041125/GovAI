package com.govai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionDTO {

    private Long positionId;

    private String positionName;

    private Integer predictedApplyNum;

    private Double predictedRatio;

    private String level;

    private String advice;
}
