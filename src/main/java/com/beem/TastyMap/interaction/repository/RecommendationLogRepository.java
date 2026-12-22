package com.beem.TastyMap.interaction.repository;

import com.beem.TastyMap.interaction.entity.RecommendationLogEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RecommendationLogRepository extends JpaRepository<RecommendationLogEntity, Long> {

    Optional<RecommendationLogEntity> findByRequestId(String requestId);

    boolean existsByRequestId(String requestId);
}
