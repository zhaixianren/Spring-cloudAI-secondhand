package com.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.secondhand.entity.ChatMessage;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ChatMessageMapper extends BaseMapper<ChatMessage> {

    @Select("SELECT * FROM chat_message WHERE session_id = #{sessionId} ORDER BY create_time DESC LIMIT #{offset}, #{size}")
    List<ChatMessage> selectBySessionId(@Param("sessionId") Integer sessionId,
                                           @Param("offset") int offset,
                                           @Param("size") int size);

    @Select("SELECT COUNT(*) FROM chat_message WHERE session_id = #{sessionId}")
    Long countBySessionId(@Param("sessionId") Integer sessionId);

    @Select("SELECT * FROM chat_message WHERE session_id = #{sessionId} ORDER BY create_time DESC LIMIT #{limit}")
    List<ChatMessage> selectRecentBySessionId(@Param("sessionId") Integer sessionId, @Param("limit") int limit);

    @Insert("INSERT INTO chat_message (session_id, sender_id, receiver_id, content, message_type, is_read, create_time) " +
            "VALUES (#{sessionId}, #{senderId}, #{receiverId}, #{content}, #{messageType}, 0, NOW())")
    @Options(useGeneratedKeys = true, keyProperty = "messageId")
    int insert(ChatMessage message);

    @Update("UPDATE chat_message SET is_read = 1 WHERE session_id = #{sessionId} AND receiver_id = #{userId} AND is_read = 0")
    int markAsRead(@Param("sessionId") Integer sessionId, @Param("userId") Integer userId);
}

