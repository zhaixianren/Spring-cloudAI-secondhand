package com.secondhand.mapper;

import com.secondhand.entity.CreditScore;
import org.apache.ibatis.annotations.*;

/** MyBatis mapper for `credit_score`. */
@Mapper
public interface CreditScoreMapper {
    @Select("SELECT * FROM credit_score WHERE user_id = #{userId}")
    CreditScore selectByUserId(@Param("userId") Integer userId);
    
    @Insert("INSERT INTO credit_score (user_id, credit_score, completion_rate, dispute_rate, last_update_time) " +
            "VALUES (#{userId}, #{creditScore}, #{completionRate}, #{disputeRate}, NOW())")
    int insert(CreditScore creditScore);
    
    @Update("UPDATE credit_score SET credit_score = #{creditScore}, completion_rate = #{completionRate}, " +
            "dispute_rate = #{disputeRate}, last_update_time = NOW() WHERE user_id = #{userId}")
    int update(CreditScore creditScore);
}
