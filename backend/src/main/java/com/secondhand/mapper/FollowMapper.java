package com.secondhand.mapper;

import com.secondhand.entity.Follow;
import org.apache.ibatis.annotations.*;

/** MyBatis mapper for `follow`. */
@Mapper
public interface FollowMapper {
    @Insert("INSERT INTO follow (follower_id, following_id, create_time) VALUES (#{followerId}, #{followingId}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "followId")
    int insert(Follow follow);
    
    @Delete("DELETE FROM follow WHERE follower_id = #{followerId} AND following_id = #{followingId}")
    int delete(@Param("followerId") Integer followerId, @Param("followingId") Integer followingId);
    
    @Select("SELECT * FROM follow WHERE follower_id = #{followerId} AND following_id = #{followingId}")
    Follow selectByFollowerAndFollowing(@Param("followerId") Integer followerId, @Param("followingId") Integer followingId);
    
    @Select("SELECT COUNT(*) FROM follow WHERE following_id = #{followingId}")
    Long countFollowers(@Param("followingId") Integer followingId);
    
    @Select("SELECT COUNT(*) FROM follow WHERE follower_id = #{followerId}")
    Long countFollowing(@Param("followerId") Integer followerId);
}

