package com.govai.dto.response;

import com.govai.entity.Question;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WrongQuestionVO {

    private Long id;

    private Long userId;

    private Long questionId;

    private Integer wrongCount;

    private Integer correctCount;

    private LocalDateTime lastWrongTime;

    private LocalDateTime lastCorrectTime;

    private String note;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private Question question;
}
