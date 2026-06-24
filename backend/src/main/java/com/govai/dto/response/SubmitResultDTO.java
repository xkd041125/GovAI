package com.govai.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitResultDTO {

    private Boolean correct;

    private String answer;

    private String analysis;

    private String message;
}
