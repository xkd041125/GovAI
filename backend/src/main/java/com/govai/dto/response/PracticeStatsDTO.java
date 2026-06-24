package com.govai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PracticeStatsDTO {

    private Long totalQuestions;

    private Double correctRate;

    private List<TypeStatsDTO> byType;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TypeStatsDTO {
        private String type;
        private Long count;
        private Long correctCount;
        private Double correctRate;
    }
}
