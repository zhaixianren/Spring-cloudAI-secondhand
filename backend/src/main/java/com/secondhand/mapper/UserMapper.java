package com.secondhand.mapper;

import com.secondhand.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/** MyBatis mapper for `user`. */
@Mapper
public interface UserMapper {
    @Select("SELECT * FROM user WHERE user_id = #{id}")
    User selectById(@Param("id") Integer id);
    
    @Select("SELECT * FROM user WHERE phone = #{phone}")
    User selectByPhone(@Param("phone") String phone);
    
    @Select("SELECT COUNT(*) FROM user WHERE phone = #{phone}")
    Long countByPhone(@Param("phone") String phone);
    
    @Insert("INSERT INTO user (phone, password, nickname, avatar_url, role, status, create_time, update_time) " +
            "VALUES (#{phone}, #{password}, #{nickname}, #{avatarUrl}, #{role}, #{status}, NOW(), NOW())")
    int insert(User user);
    
    @Update("UPDATE user SET nickname = #{nickname}, avatar_url = #{avatarUrl}, address = #{address}, update_time = NOW() " +
            "WHERE user_id = #{userId}")
    int updateProfile(@Param("userId") Integer userId, @Param("nickname") String nickname, 
                     @Param("avatarUrl") String avatarUrl, @Param("address") String address);
    
    @Update("UPDATE user SET update_time = NOW() WHERE user_id = #{userId}")
    int updateLastVisitTime(@Param("userId") Integer userId);
    
    @Select("SELECT * FROM user WHERE status = #{status} ORDER BY create_time DESC")
    List<User> selectByStatus(@Param("status") Byte status);
    
    @Select("SELECT * FROM user ORDER BY create_time DESC")
    List<User> selectAll();
    
    @Select("SELECT * FROM user")
    List<User> selectList();
    
    @Update("UPDATE user SET status = #{status}, update_time = NOW() WHERE user_id = #{userId}")
    int updateStatus(@Param("userId") Integer userId, @Param("status") Byte status);
    
    @Select("SELECT COUNT(*) FROM user")
    Long countAll();
}


