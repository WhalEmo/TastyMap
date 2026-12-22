package com.beem.TastyMap.interaction.repository;

import com.beem.TastyMap.interaction.entity.UserInteractionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserInteractionRepository extends JpaRepository<UserInteractionEntity, Long> {

    List<UserInteractionEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<UserInteractionEntity> findByRequestId(String requestId);
}
