package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.Position;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PositionMapper extends BaseMapper<Position> {

    @Select("SELECT * FROM position WHERE is_active = 1 ORDER BY year DESC, city")
    List<Position> selectActivePositions();

    @Select("SELECT COUNT(*) FROM position WHERE is_active = 1")
    int countActivePositions();
}
