package com.secondhand.mapper;

import com.secondhand.entity.GoodsImage;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface GoodsImageMapper {
    @Select("SELECT * FROM goods_image")
    List<GoodsImage> selectAll();
}

