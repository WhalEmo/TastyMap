package com.beem.TastyMap.visit.repo;

import com.beem.TastyMap.visit.dto.VisitResponseDTO;
import com.beem.TastyMap.visit.entity.QVisitEntity;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

public class VisitRepoCustomImpl implements VisitRepoCustom{
    private final JPAQueryFactory queryFactory;

    public VisitRepoCustomImpl(JPAQueryFactory queryFactory) {
        this.queryFactory = queryFactory;
    }

    @Override
    public Page<VisitResponseDTO> findUserVisits(Long userId, Pageable pageable) {
        QVisitEntity visit = QVisitEntity.visitEntity;

        List<VisitResponseDTO> results = queryFactory
                .select(Projections.constructor(VisitResponseDTO.class,
                        visit.id,
                        visit.createdAt,
                        visit.placeEmbedded.placeId,
                        visit.placeEmbedded.placeName,
                        visit.placeEmbedded.categories,
                        visit.placeEmbedded.city,
                        visit.placeEmbedded.district,
                        visit.placeEmbedded.neighbourhood,
                        visit.placeEmbedded.formattedAddress,
                        visit.placeEmbedded.latitude,
                        visit.placeEmbedded.longitude,
                        visit.placeEmbedded.tastyMapRating,
                        visit.placeEmbedded.googleRating
                ))
                .from(visit)
                .where(visit.user.id.eq(userId).and(visit.isDelete.isFalse()))
                .orderBy(visit.createdAt.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        Long totalCount = queryFactory
                .select(visit.count())
                .from(visit)
                .where(visit.user.id.eq(userId).and(visit.isDelete.isFalse()))
                .fetchOne();

        long total = totalCount != null ? totalCount : 0L;

        return new PageImpl<>(results, pageable, total);
    }
}
