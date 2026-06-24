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
public class RecommendResultDTO {

    private UserProfileDTO profile;

    private List<PositionScoreDTO> eligible;

    private List<PositionScoreDTO> ineligible;
}
