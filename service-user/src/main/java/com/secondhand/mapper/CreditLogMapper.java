package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.CreditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CreditLogMapper extends BaseMapper<CreditLog> {

    @Select("SELECT * FROM credit_log WHERE user_id = #{userId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<CreditLog> selectByUserId(@Param("userId") Integer userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM credit_log WHERE user_id = #{userId}")
    Long countByUserId(@Param("userId") Integer userId);
}
