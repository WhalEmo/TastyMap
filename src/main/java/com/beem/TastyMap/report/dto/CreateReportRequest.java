package com.beem.TastyMap.report.dto;
import com.beem.TastyMap.report.model.ReportReason;
import com.beem.TastyMap.report.model.ReportTargetType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReportRequest(
        @NotNull
        Long targetId,

        @NotNull
        ReportTargetType targetType,

        @NotNull
        ReportReason reason,

        @Size(max = 300)
        String description
) {}
