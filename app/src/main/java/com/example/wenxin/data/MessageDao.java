package com.example.wenxin.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface MessageDao {

    @Insert
    void insert(MessageEntity message);

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    List<MessageEntity> getMessagesByConversationId(long conversationId);

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    void deleteByConversationId(long conversationId);

    @Query("DELETE FROM messages")
    void deleteAll();
}
