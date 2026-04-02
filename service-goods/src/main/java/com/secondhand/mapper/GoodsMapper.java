package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.Goods;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `goods`. */
@Mapper
public interface GoodsMapper extends BaseMapper<Goods> {
    @Select("SELECT * FROM goods WHERE goods_id = #{id}")
    Goods selectById(@Param("id") Integer id);

    @Insert("INSERT INTO goods (user_id, category_id, title, description, price, original_price, status, create_time, update_time) " +
            "VALUES (#{userId}, #{categoryId}, #{title}, #{description}, #{price}, #{originalPrice}, #{status}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "goodsId")
    int insert(Goods goods);

    @Update("UPDATE goods SET status = #{status}, audit_reason = #{reason}, update_time = NOW() WHERE goods_id = #{goodsId}")
    int updateStatus(@Param("goodsId") Integer goodsId, @Param("status") Byte status, @Param("reason") String reason);

    @Update("UPDATE goods SET title = #{title}, description = #{description}, price = #{price}, original_price = #{originalPrice}, category_id = #{categoryId}, update_time = NOW() WHERE goods_id = #{goodsId}")
    int updateGoods(@Param("goodsId") Integer goodsId,
                     @Param("title") String title,
                     @Param("description") String description,
                     @Param("price") java.math.BigDecimal price,
                     @Param("originalPrice") java.math.BigDecimal originalPrice,
                     @Param("categoryId") Integer categoryId);

    @Update("UPDATE goods SET view_count = COALESCE(view_count, 0) + 1 WHERE goods_id = #{goodsId}")
    int incrementViewCount(@Param("goodsId") Integer goodsId);

    @Update("UPDATE goods SET collect_count = COALESCE(collect_count, 0) + 1 WHERE goods_id = #{goodsId}")
    int incrementCollectCount(@Param("goodsId") Integer goodsId);

    @Update("UPDATE goods SET collect_count = GREATEST(COALESCE(collect_count, 0) - 1, 0) WHERE goods_id = #{goodsId}")
    int decrementCollectCount(@Param("goodsId") Integer goodsId);

    @Select("SELECT * FROM goods WHERE status = #{status} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> selectByStatusWithPage(@Param("status") Byte status, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods WHERE status = #{status}")
    Long countByStatus(@Param("status") Byte status);

    @Select("SELECT * FROM goods WHERE status = #{status} AND category_id = #{categoryId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> selectByStatusAndCategory(@Param("status") Byte status, @Param("categoryId") Integer categoryId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods WHERE status = #{status} AND category_id = #{categoryId}")
    Long countByStatusAndCategory(@Param("status") Byte status, @Param("categoryId") Integer categoryId);

    @Select("SELECT * FROM goods WHERE status = #{status} AND (title LIKE CONCAT('%', #{keyword}, '%') OR description LIKE CONCAT('%', #{keyword}, '%')) " +
            "ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> searchByKeyword(@Param("status") Byte status, @Param("keyword") String keyword,
                                 @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods WHERE status = #{status} AND (title LIKE CONCAT('%', #{keyword}, '%') OR description LIKE CONCAT('%', #{keyword}, '%'))")
    Long countByKeyword(@Param("status") Byte status, @Param("keyword") String keyword);

    @Select("SELECT * FROM goods WHERE status = 1 ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> selectOnSaleWithPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods WHERE status = 1")
    Long countOnSale();

    @Select("SELECT * FROM goods WHERE user_id = #{userId} AND status = 1 ORDER BY create_time DESC")
    List<Goods> selectOnSaleByUserId(@Param("userId") Integer userId);

    // ====== Internal admin list queries (used by service-user via Feign) ======

    @Select("SELECT * FROM goods WHERE status = 0 ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> selectPendingWithPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods WHERE status = 0")
    Long countPending();

    @Select("SELECT * FROM goods ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Goods> selectAllWithPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM goods")
    Long countAll();
}

