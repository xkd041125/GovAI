package com.govai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisSummaryDTO {

    private List<TrendDTO> byYear;

    private List<CityHeatDTO> byCity;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendDTO {
        private Integer year;
        private Long positionCount;
        private Long recruitNum;
        private Long applyNum;
        private Double ratio;
        private Double entryScore;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CityHeatDTO {
        private String city;
        private Long positionCount;
        private Long recruitNum;
        private Double ratio;
        private Double entryScore;
    }
}
