package com.example.wenxin.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface ConversationDao {

    @Insert
    long insert(ConversationEntity conversation);

    @Update
    void update(ConversationEntity conversation);

    @Query("SELECT * FROM conversations ORDER BY lastMessageTime DESC")
    List<ConversationEntity> getAllConversations();

    @Query("SELECT * FROM conversations WHERE id = :conversationId")
    ConversationEntity getConversationById(long conversationId);

    @Query("DELETE FROM conversations WHERE id = :conversationId")
    void deleteConversation(long conversationId);

    @Query("DELETE FROM conversations")
    void deleteAll();
}
