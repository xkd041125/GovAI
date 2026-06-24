package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.WrongQuestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WrongQuestionMapper extends BaseMapper<WrongQuestion> {

    @Select("SELECT wq.* FROM wrong_question wq WHERE wq.user_id = #{userId} ORDER BY wq.last_wrong_time DESC")
    List<WrongQuestion> selectByUserId(Long userId);
}
