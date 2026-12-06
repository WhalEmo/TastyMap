package com.beem.TastyMap.report.service;

import com.beem.TastyMap.exceptions.CustomExceptions;
import com.beem.TastyMap.report.dto.CreateReportRequest;
import com.beem.TastyMap.report.entity.Report;
import com.beem.TastyMap.report.model.ReportStatus;
import com.beem.TastyMap.report.model.ReportTargetType;
import com.beem.TastyMap.report.repository.ReportRepository;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final MessageSource messageSource;

    public ReportService(ReportRepository reportRepository, MessageSource messageSource) {
        this.reportRepository = reportRepository;
        this.messageSource = messageSource;
    }

    private String getMessage(String code) {
        return messageSource.getMessage(code, null, LocaleContextHolder.getLocale());
    }

    @Transactional
    public void createReport(Long reporterId, CreateReportRequest request) {
        if (request.targetType() == ReportTargetType.USER && reporterId.equals(request.targetId())) {
            throw new CustomExceptions.BadRequestException(getMessage("report.self.not.allowed"));
        }

        boolean alreadyReported = reportRepository.existsByReporterIdAndTargetIdAndTargetTypeAndStatus(
                reporterId,
                request.targetId(),
                request.targetType(),
                ReportStatus.PENDING
        );

        if (alreadyReported) {
            throw new CustomExceptions.AlreadyExistsException(getMessage("report.already.under.review"));
        }

        String cleanDescription = (request.description() != null && !request.description().isBlank())
                ? request.description().trim()
                : null;

        Report report = Report.builder()
                .reporterId(reporterId)
                .targetId(request.targetId())
                .targetType(request.targetType())
                .reason(request.reason())
                .description(cleanDescription)
                .status(ReportStatus.PENDING)
                .build();

        try {
            reportRepository.saveAndFlush(report);
        } catch (DataIntegrityViolationException e) {
            throw new CustomExceptions.AlreadyExistsException(getMessage("report.already.under.review"));
        }
    }
}