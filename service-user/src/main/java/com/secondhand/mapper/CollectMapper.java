package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.Collect;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface CollectMapper extends BaseMapper<Collect> {
    @Insert("INSERT INTO collect (user_id, goods_id, create_time) VALUES (#{userId}, #{goodsId}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "collectId")
    int insert(Collect collect);

    @Delete("DELETE FROM collect WHERE user_id = #{userId} AND goods_id = #{goodsId}")
    int deleteByUserAndGoods(@Param("userId") Integer userId, @Param("goodsId") Integer goodsId);

    @Select("SELECT * FROM collect WHERE user_id = #{userId} AND goods_id = #{goodsId}")
    Collect selectByUserAndGoods(@Param("userId") Integer userId, @Param("goodsId") Integer goodsId);

    @Select("SELECT * FROM collect WHERE user_id = #{userId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Collect> selectByUserIdWithPage(@Param("userId") Integer userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM collect WHERE user_id = #{userId}")
    Long countByUserId(@Param("userId") Integer userId);
}

