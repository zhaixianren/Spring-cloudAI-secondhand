package com.secondhand.mapper;

import com.secondhand.entity.Goods;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `goods`（order 需要的最小集合）。 */
@Mapper
public interface GoodsMapper {
    @Select("SELECT * FROM secondhand_db_goods.goods WHERE goods_id = #{id}")
    Goods selectById(@Param("id") Integer id);

    @Update("UPDATE secondhand_db_goods.goods SET status = #{status}, audit_reason = #{reason}, update_time = NOW() WHERE goods_id = #{goodsId}")
    int updateStatus(@Param("goodsId") Integer goodsId, @Param("status") Byte status, @Param("reason") String reason);

    @Update("UPDATE secondhand_db_goods.goods SET status = #{newStatus}, audit_reason = #{reason}, update_time = NOW() " +
            "WHERE goods_id = #{goodsId} AND status = #{currentStatus}")
    int updateStatusIfCurrent(@Param("goodsId") Integer goodsId,
                              @Param("currentStatus") Byte currentStatus,
                              @Param("newStatus") Byte newStatus,
                              @Param("reason") String reason);
}

