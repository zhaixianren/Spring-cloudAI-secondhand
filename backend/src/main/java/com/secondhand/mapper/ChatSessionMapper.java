package com.secondhand.mapper;

import com.secondhand.entity.ChatSession;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ChatSessionMapper {
    @Select("SELECT * FROM chat_session WHERE session_id = #{sessionId}")
    ChatSession selectById(@Param("sessionId") Integer sessionId);
    
    @Select("SELECT * FROM chat_session WHERE (user1_id = #{userId} OR user2_id = #{userId}) ORDER BY last_message_time DESC")
    List<ChatSession> selectByUserId(@Param("userId") Integer userId);
    
    @Select("SELECT * FROM chat_session WHERE ((user1_id = #{user1Id} AND user2_id = #{user2Id}) OR (user1_id = #{user2Id} AND user2_id = #{user1Id}))")
    ChatSession selectByUserPair(@Param("user1Id") Integer user1Id, @Param("user2Id") Integer user2Id);
    
    @Insert("INSERT INTO chat_session (user1_id, user2_id, goods_id, create_time, update_time) " +
            "VALUES (#{user1Id}, #{user2Id}, #{goodsId}, NOW(), NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "sessionId")
    int insert(ChatSession session);
    
    @Update("UPDATE chat_session SET last_message = #{lastMessage}, last_message_time = NOW(), " +
            "user1_unread = CASE WHEN #{senderId} = user2_id THEN user1_unread + 1 ELSE user1_unread END, " +
            "user2_unread = CASE WHEN #{senderId} = user1_id THEN user2_unread + 1 ELSE user2_unread END, " +
            "update_time = NOW() WHERE session_id = #{sessionId}")
    int updateLastMessage(@Param("sessionId") Integer sessionId, 
                         @Param("lastMessage") String lastMessage,
                         @Param("senderId") Integer senderId);
    
    @Update("UPDATE chat_session SET user1_unread = 0 WHERE session_id = #{sessionId} AND user1_id = #{userId}")
    int clearUser1Unread(@Param("sessionId") Integer sessionId, @Param("userId") Integer userId);
    
    @Update("UPDATE chat_session SET user2_unread = 0 WHERE session_id = #{sessionId} AND user2_id = #{userId}")
    int clearUser2Unread(@Param("sessionId") Integer sessionId, @Param("userId") Integer userId);
    
    @Select("SELECT COUNT(*) FROM chat_session WHERE (user1_id = #{userId} AND user1_unread > 0) OR (user2_id = #{userId} AND user2_unread > 0)")
    Long countUnreadSessions(@Param("userId") Integer userId);
}


