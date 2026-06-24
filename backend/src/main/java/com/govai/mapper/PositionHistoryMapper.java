package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.PositionHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PositionHistoryMapper extends BaseMapper<PositionHistory> {

    @Select("SELECT * FROM position_history WHERE position_id = #{positionId} ORDER BY year DESC")
    List<PositionHistory> selectByPositionId(Long positionId);
}
