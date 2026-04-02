package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.GoodsImage;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `goods_image`. */
@Mapper
public interface GoodsImageMapper extends BaseMapper<GoodsImage> {
    @Insert("INSERT INTO goods_image (goods_id, image_url, sort_order, create_time) VALUES (#{goodsId}, #{imageUrl}, #{sortOrder}, NOW())")
    int insert(GoodsImage image);

    @Select("SELECT * FROM goods_image WHERE goods_id = #{goodsId} ORDER BY sort_order ASC")
    List<GoodsImage> selectByGoodsId(@Param("goodsId") Integer goodsId);

    @Select("SELECT * FROM goods_image WHERE image_id = #{imageId}")
    GoodsImage selectById(@Param("imageId") Integer imageId);

    @Delete("DELETE FROM goods_image WHERE image_id = #{imageId}")
    int deleteById(@Param("imageId") Integer imageId);

    @Select("SELECT * FROM goods_image")
    List<GoodsImage> selectAll();
}

