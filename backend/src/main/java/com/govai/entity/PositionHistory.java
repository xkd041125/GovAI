package com.govai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("position_history")
public class PositionHistory {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long positionId;

    private Integer year;

    private Integer applyNum;

    private Integer recruitNum;

    private BigDecimal entryScore;

    private BigDecimal ratio;

    private LocalDateTime createTime;
}
