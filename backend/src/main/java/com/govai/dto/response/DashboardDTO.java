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
public class DashboardDTO {

    private UserProfileDTO profile;
    private List<StatCard> stats;
    private List<String> tasks;
    private List<TopPosition> topPositions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatCard {
        private String label;
        private String value;
        private String unit;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopPosition {
        private Long id;
        private String name;
        private String department;
        private String city;
        private Integer score;
    }
}
