package com.secondhand.mapper;

import com.secondhand.entity.User;
import org.apache.ibatis.annotations.*;

/** MyBatis mapper for `user`（order 需要卖家/买家信息）。 */
@Mapper
public interface UserMapper {
    @Select("SELECT * FROM user WHERE user_id = #{id}")
    User selectById(@Param("id") Integer id);
}

