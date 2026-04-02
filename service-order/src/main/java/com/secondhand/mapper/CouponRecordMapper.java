package com.secondhand.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CouponRecordMapper {

    @Insert("INSERT IGNORE INTO coupon_record (user_id, status, claimed_time, create_time, update_time) " +
            "VALUES (#{userId}, 1, NOW(), NOW(), NOW())")
    int insertClaimIfAbsent(@Param("userId") Integer userId);

    @Select("SELECT COUNT(1) FROM coupon_record WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Integer userId);

    @Select("SELECT status FROM coupon_record WHERE user_id = #{userId} LIMIT 1")
    Integer selectStatusByUserId(@Param("userId") Integer userId);

    @Update("UPDATE coupon_record SET status = 2, used_time = NOW(), used_order_id = #{orderId}, update_time = NOW() " +
            "WHERE user_id = #{userId} AND status = 1")
    int markUsed(@Param("userId") Integer userId, @Param("orderId") Integer orderId);
}

