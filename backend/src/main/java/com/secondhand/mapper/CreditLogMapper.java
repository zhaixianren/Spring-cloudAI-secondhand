package com.secondhand.mapper;

import com.secondhand.entity.CreditLog;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `credit_log`. */
@Mapper
public interface CreditLogMapper {
    @Insert("INSERT INTO credit_log (user_id, score_change, reason, operator_id, create_time) " +
            "VALUES (#{userId}, #{scoreChange}, #{reason}, #{operatorId}, NOW())")
    int insert(CreditLog log);
    
    @Select("SELECT * FROM credit_log WHERE user_id = #{userId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<CreditLog> selectByUserId(@Param("userId") Integer userId, @Param("offset") int offset, @Param("size") int size);
    
    @Select("SELECT COUNT(*) FROM credit_log WHERE user_id = #{userId}")
    Long countByUserId(@Param("userId") Integer userId);
}
