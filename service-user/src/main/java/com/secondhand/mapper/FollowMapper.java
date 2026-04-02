package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.Follow;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface FollowMapper extends BaseMapper<Follow> {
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

    @Select("SELECT * FROM follow WHERE follower_id = #{followerId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Follow> selectFollowingWithPage(@Param("followerId") Integer followerId,
                                         @Param("offset") int offset,
                                         @Param("size") int size);

    @Select("SELECT * FROM follow WHERE following_id = #{followingId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Follow> selectFollowersWithPage(@Param("followingId") Integer followingId,
                                         @Param("offset") int offset,
                                         @Param("size") int size);
}

