package com.secondhand.mapper;

import com.secondhand.entity.Goods;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `goods`（shop 页需要在售商品）。 */
@Mapper
public interface GoodsMapper {
    @Select("SELECT * FROM secondhand_db_goods.goods WHERE goods_id = #{id}")
    Goods selectById(@Param("id") Integer id);

    @Update("UPDATE secondhand_db_goods.goods SET collect_count = COALESCE(collect_count, 0) + 1 WHERE goods_id = #{goodsId}")
    int incrementCollectCount(@Param("goodsId") Integer goodsId);

    @Update("UPDATE secondhand_db_goods.goods SET collect_count = GREATEST(COALESCE(collect_count, 0) - 1, 0) WHERE goods_id = #{goodsId}")
    int decrementCollectCount(@Param("goodsId") Integer goodsId);

    @Update("UPDATE goods SET status = #{status}, audit_reason = #{reason}, update_time = NOW() WHERE goods_id = #{goodsId}")
    int updateStatus(@Param("goodsId") Integer goodsId, @Param("status") Byte status, @Param("reason") String reason);

    @Update("UPDATE goods SET title = #{title}, description = #{description}, price = #{price}, original_price = #{originalPrice}, category_id = #{categoryId}, update_time = NOW() WHERE goods_id = #{goodsId}")
    int updateGoods(@Param("goodsId") Integer goodsId,
                    @Param("title") String title,
                    @Param("description") String description,
                    @Param("price") java.math.BigDecimal price,
                    @Param("originalPrice") java.math.BigDecimal originalPrice,
                    @Param("categoryId") Integer categoryId);

    @Select("SELECT * FROM goods WHERE status = 0 ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> selectPendingWithPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods WHERE status = 0")
    Long countPending();

    @Select("SELECT * FROM goods ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> selectAllWithPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods")
    Long countAll();

    @Select("SELECT COUNT(*) FROM goods WHERE status = #{status}")
    Long countByStatus(@Param("status") Byte status);

    @Select("SELECT * FROM goods WHERE user_id = #{userId} AND status = 1 ORDER BY create_time DESC")
    List<Goods> selectOnSaleByUserId(@Param("userId") Integer userId);
}

