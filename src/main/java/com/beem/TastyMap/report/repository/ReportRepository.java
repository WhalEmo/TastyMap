package com.beem.TastyMap.report.repository;

import com.beem.TastyMap.report.entity.Report;
import com.beem.TastyMap.report.model.ReportStatus;
import com.beem.TastyMap.report.model.ReportTargetType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsByReporterIdAndTargetIdAndTargetTypeAndStatus(
            Long reporterId,
            Long targetId,
            ReportTargetType targetType,
            ReportStatus status
    );
}
