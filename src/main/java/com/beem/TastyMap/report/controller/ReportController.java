package com.beem.TastyMap.report.controller;

import com.beem.TastyMap.report.dto.CreateReportRequest;
import com.beem.TastyMap.report.service.ReportService;
import com.beem.TastyMap.user.account.model.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @PostMapping
    public ResponseEntity<Void> createReport(
            @Valid @RequestBody CreateReportRequest request,
            Authentication authentication
    ) {
        Long myId = (Long) authentication.getPrincipal();
        reportService.createReport(myId, request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
