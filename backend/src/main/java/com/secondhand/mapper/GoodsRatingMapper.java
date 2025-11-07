package com.secondhand.mapper;

import com.secondhand.entity.GoodsRating;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `goods_rating`. */
@Mapper
public interface GoodsRatingMapper {
    @Select("SELECT * FROM goods_rating WHERE rating_id = #{id}")
    GoodsRating selectById(@Param("id") Integer id);
    
    @Select("SELECT * FROM goods_rating WHERE order_id = #{orderId}")
    GoodsRating selectByOrderId(@Param("orderId") Integer orderId);
    
    @Select("SELECT * FROM goods_rating WHERE goods_id = #{goodsId} ORDER BY create_time DESC")
    List<GoodsRating> selectByGoodsId(@Param("goodsId") Integer goodsId);
    
    @Select("SELECT * FROM goods_rating WHERE seller_id = #{sellerId} ORDER BY create_time DESC")
    List<GoodsRating> selectBySellerId(@Param("sellerId") Integer sellerId);
    
    @Insert("INSERT INTO goods_rating (order_id, goods_id, buyer_id, seller_id, rating, comment, is_auto, create_time) " +
            "VALUES (#{orderId}, #{goodsId}, #{buyerId}, #{sellerId}, #{rating}, #{comment}, #{isAuto}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "ratingId")
    int insert(GoodsRating rating);
    
    @Select("SELECT AVG(rating) FROM goods_rating WHERE seller_id = #{sellerId}")
    Double getAverageRatingBySellerId(@Param("sellerId") Integer sellerId);
    
    @Select("SELECT COUNT(*) FROM goods_rating WHERE seller_id = #{sellerId}")
    Long countBySellerId(@Param("sellerId") Integer sellerId);
    
    @Select("SELECT order_id FROM `order` WHERE order_status = 3 AND complete_time IS NOT NULL " +
            "AND complete_time < DATE_SUB(NOW(), INTERVAL 1 DAY) " +
            "AND order_id NOT IN (SELECT order_id FROM goods_rating)")
    List<Integer> selectOrdersNeedingAutoRating();
}

