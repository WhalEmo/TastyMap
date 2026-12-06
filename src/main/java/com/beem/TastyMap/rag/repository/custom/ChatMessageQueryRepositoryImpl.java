package com.beem.TastyMap.rag.repository.custom;

import com.beem.TastyMap.rag.data.enums.MessageRole;
import com.beem.TastyMap.rag.entity.ChatMessageEntity;
import com.beem.TastyMap.rag.entity.QChatMessageEntity;
import com.beem.TastyMap.rag.entity.QChatSessionEntity;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class ChatMessageQueryRepositoryImpl implements ChatMessageQueryRepository {

    private final JPAQueryFactory queryFactory;

    public ChatMessageQueryRepositoryImpl(JPAQueryFactory queryFactory) {
        this.queryFactory = queryFactory;
    }

    @Override
    public List<ChatMessageEntity> findMessagesBySessionAndUser(
            String sessionId,
            Long userId,
            Long beforeId,
            int limit
    ) {
        QChatMessageEntity message = QChatMessageEntity.chatMessageEntity;
        QChatSessionEntity session = QChatSessionEntity.chatSessionEntity;

        BooleanBuilder predicate = new BooleanBuilder()
                .and(session.id.eq(sessionId))
                .and(session.userId.eq(userId));

        if (beforeId != null) {
            predicate.and(message.id.lt(beforeId));
        }

        return queryFactory
                .selectFrom(message)
                .innerJoin(message.session, session)
                .where(predicate)
                .orderBy(message.id.desc())
                .limit(limit)
                .fetch();
    }
}