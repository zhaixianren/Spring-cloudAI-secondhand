package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.Notification;
import org.apache.ibatis.annotations.*;

import java.util.List;

/** MyBatis mapper for `notification`. */
@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
    @Select("SELECT * FROM notification WHERE notification_id = #{id}")
    Notification selectById(@Param("id") Integer id);

    @Insert("INSERT INTO notification (user_id, type, title, content, related_id, related_type, action_url, is_read, create_time) " +
            "VALUES (#{userId}, #{type}, #{title}, #{content}, #{relatedId}, #{relatedType}, #{actionUrl}, #{isRead}, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "notificationId")
    int insert(Notification notification);

    @Select("SELECT * FROM notification WHERE user_id = #{userId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<Notification> selectByUserIdWithPage(@Param("userId") Integer userId, @Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM notification WHERE user_id = #{userId}")
    Long countByUserId(@Param("userId") Integer userId);

    @Select("SELECT COUNT(*) FROM notification WHERE user_id = #{userId} AND is_read = 0")
    Long countUnreadByUserId(@Param("userId") Integer userId);

    @Update("UPDATE notification SET is_read = 1 WHERE notification_id = #{notificationId}")
    int markAsRead(@Param("notificationId") Integer notificationId);

    @Update("UPDATE notification SET is_read = 1 WHERE user_id = #{userId}")
    int markAllAsRead(@Param("userId") Integer userId);

    @Delete("DELETE FROM notification WHERE notification_id = #{notificationId}")
    int deleteById(@Param("notificationId") Integer notificationId);
}

