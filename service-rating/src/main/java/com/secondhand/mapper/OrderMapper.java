package com.secondhand.mapper;

import com.secondhand.entity.Order;
import org.apache.ibatis.annotations.*;

/** MyBatis mapper for `order` (rating service 需要的最小集合). */
@Mapper
public interface OrderMapper {
    @Select("SELECT * FROM `order` WHERE order_id = #{id}")
    Order selectById(@Param("id") Integer id);
}

