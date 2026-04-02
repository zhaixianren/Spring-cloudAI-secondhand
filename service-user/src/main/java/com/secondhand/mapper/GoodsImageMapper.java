package com.secondhand.mapper;

import com.secondhand.entity.GoodsImage;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `goods_image`（shop 封面图）。 */
@Mapper
public interface GoodsImageMapper {
    @Select("SELECT * FROM goods_image WHERE goods_id = #{goodsId} ORDER BY sort_order ASC")
    List<GoodsImage> selectByGoodsId(@Param("goodsId") Integer goodsId);

    @Select("SELECT * FROM goods_image WHERE image_id = #{imageId}")
    GoodsImage selectById(@Param("imageId") Integer imageId);

    @Delete("DELETE FROM goods_image WHERE image_id = #{imageId}")
    int deleteById(@Param("imageId") Integer imageId);
}

