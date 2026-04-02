package com.secondhand.mapper;

import com.secondhand.entity.GoodsImage;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `goods_image`（order 需要的最小集合）。 */
@Mapper
public interface GoodsImageMapper {
    @Select("SELECT * FROM secondhand_db_goods.goods_image WHERE goods_id = #{goodsId} ORDER BY sort_order ASC")
    List<GoodsImage> selectByGoodsId(@Param("goodsId") Integer goodsId);
}

