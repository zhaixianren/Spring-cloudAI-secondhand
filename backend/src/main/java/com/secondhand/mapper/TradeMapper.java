package com.secondhand.mapper;

import com.secondhand.entity.Trade;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

/** MyBatis mapper for `trade`. */
@Mapper
public interface TradeMapper {
    @Select("SELECT * FROM trade WHERE trade_id = #{id}")
    Trade selectById(@Param("id") Integer id);
    
    @Select("SELECT * FROM trade WHERE (seller_id = #{userId} OR buyer_id = #{userId}) ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Trade> selectByUserId(@Param("userId") Integer userId, @Param("offset") int offset, @Param("size") int size);
    
    @Select("SELECT COUNT(*) FROM trade WHERE (seller_id = #{userId} OR buyer_id = #{userId})")
    Long countByUserId(@Param("userId") Integer userId);
    
    @Select("SELECT COUNT(*) FROM trade WHERE (seller_id = #{userId} OR buyer_id = #{userId}) AND trade_status = #{status} " +
            "AND create_time BETWEEN #{start} AND #{end}")
    Long countByUserIdAndStatus(@Param("userId") Integer userId, @Param("status") Byte status, 
                                 @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Select("SELECT COUNT(*) FROM trade WHERE trade_status = #{status} AND create_time BETWEEN #{start} AND #{end}")
    Long countByStatusAndTime(@Param("status") Byte status, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Select("SELECT COUNT(*) FROM trade WHERE (seller_id = #{userId} OR buyer_id = #{userId}) AND create_time BETWEEN #{start} AND #{end}")
    Long countByUserIdAndTime(@Param("userId") Integer userId, @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Select("SELECT COUNT(*) FROM trade WHERE trade_status = #{status} AND (seller_id = #{userId} OR buyer_id = #{userId}) AND create_time BETWEEN #{start} AND #{end}")
    Long countByUserIdAndStatusAndTime(@Param("userId") Integer userId, @Param("status") Byte status, 
                                       @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
