package com.beem.TastyMap.rag.repository;

import com.beem.TastyMap.rag.data.enums.MessageRole;
import com.beem.TastyMap.rag.entity.ChatMessageEntity;
import com.beem.TastyMap.rag.repository.custom.ChatMessageQueryRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessageEntity, Long>, ChatMessageQueryRepository
{

    List<ChatMessageEntity> findBySession_IdOrderByCreatedAtDesc(String sessionId, Pageable pageable);

    @Query("SELECT m FROM ChatMessageEntity m JOIN FETCH m.session WHERE m.clientMessageId = :clientMessageId AND m.role = :role")
    Optional<ChatMessageEntity> findByClientMessageIdAndRole(
            @Param("clientMessageId") String clientMessageId,
            @Param("role") MessageRole role
    );
}