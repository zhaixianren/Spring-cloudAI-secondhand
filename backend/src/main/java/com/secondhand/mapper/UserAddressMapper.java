package com.secondhand.mapper;

import com.secondhand.entity.UserAddress;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `user_address`. */
@Mapper
public interface UserAddressMapper {
    @Select("SELECT * FROM user_address WHERE address_id = #{id}")
    UserAddress selectById(@Param("id") Integer id);
    
    @Select("SELECT * FROM user_address WHERE user_id = #{userId} ORDER BY is_default DESC, create_time DESC")
    List<UserAddress> selectByUserId(@Param("userId") Integer userId);
    
    @Select("SELECT * FROM user_address WHERE user_id = #{userId} AND is_default = 1 LIMIT 1")
    UserAddress selectDefaultByUserId(@Param("userId") Integer userId);
    
    @Insert("INSERT INTO user_address (user_id, receiver_name, receiver_phone, receiver_address, is_default, create_time, update_time) " +
            "VALUES (#{userId}, #{receiverName}, #{receiverPhone}, #{receiverAddress}, #{isDefault}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "addressId")
    int insert(UserAddress address);
    
    @Update("UPDATE user_address SET receiver_name = #{receiverName}, receiver_phone = #{receiverPhone}, " +
            "receiver_address = #{receiverAddress}, update_time = NOW() WHERE address_id = #{addressId}")
    int update(UserAddress address);
    
    @Update("UPDATE user_address SET is_default = 0 WHERE user_id = #{userId}")
    int clearDefaultByUserId(@Param("userId") Integer userId);
    
    @Update("UPDATE user_address SET is_default = 1 WHERE address_id = #{addressId}")
    int setDefault(@Param("addressId") Integer addressId);
    
    @Delete("DELETE FROM user_address WHERE address_id = #{addressId}")
    int deleteById(@Param("addressId") Integer addressId);
}

