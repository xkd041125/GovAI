package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.Question;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    @Select("SELECT * FROM question WHERE is_active = 1 AND type = #{type} ORDER BY RAND() LIMIT #{limit}")
    List<Question> selectByTypeRandom(@Param("type") String type, @Param("limit") int limit);
}
