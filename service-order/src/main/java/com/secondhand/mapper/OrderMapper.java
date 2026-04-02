package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.Order;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `order`. */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {

    @Insert("INSERT INTO `order` (order_no, buyer_id, seller_id, goods_id, goods_title, goods_price, goods_image, " +
            "receiver_name, receiver_phone, receiver_address, order_status, remark, create_time, update_time) " +
            "VALUES (#{orderNo}, #{buyerId}, #{sellerId}, #{goodsId}, #{goodsTitle}, #{goodsPrice}, #{goodsImage}, " +
            "#{receiverName}, #{receiverPhone}, #{receiverAddress}, #{orderStatus}, #{remark}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "orderId")
    int insert(Order order);

    @Update("UPDATE `order` SET order_status = #{status}, pay_time = NOW(), update_time = NOW() WHERE order_id = #{orderId}")
    int updateStatusToPaid(@Param("orderId") Integer orderId, @Param("status") Byte status);

    @Update("UPDATE `order` SET order_status = #{status}, ship_time = NOW(), update_time = NOW() WHERE order_id = #{orderId}")
    int updateStatusToShipped(@Param("orderId") Integer orderId, @Param("status") Byte status);

    @Update("UPDATE `order` SET order_status = #{status}, complete_time = NOW(), update_time = NOW() WHERE order_id = #{orderId}")
    int updateStatusToCompleted(@Param("orderId") Integer orderId, @Param("status") Byte status);

    @Update("UPDATE `order` SET order_status = #{status}, cancel_time = NOW(), cancel_reason = #{reason}, update_time = NOW() WHERE order_id = #{orderId}")
    int updateStatusToCancelled(@Param("orderId") Integer orderId, @Param("status") Byte status, @Param("reason") String reason);

    @Select("SELECT * FROM `order` WHERE buyer_id = #{buyerId} ORDER BY create_time DESC")
    List<Order> selectByBuyerId(@Param("buyerId") Integer buyerId);

    @Select("SELECT * FROM `order` WHERE seller_id = #{sellerId} ORDER BY create_time DESC")
    List<Order> selectBySellerId(@Param("sellerId") Integer sellerId);

    /** 进行中的订单：待付款/待发货/待收货，用于防重复下单 */
    @Select("SELECT * FROM `order` WHERE buyer_id = #{buyerId} AND goods_id = #{goodsId} AND order_status IN (0, 1, 2) ORDER BY create_time DESC LIMIT 1")
    Order selectActiveByBuyerAndGoods(@Param("buyerId") Integer buyerId, @Param("goodsId") Integer goodsId);
}

