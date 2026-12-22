package com.beem.TastyMap.scanability.controller;

import com.beem.TastyMap.scanability.dto.ScanEligibilityQuery;
import com.beem.TastyMap.scanability.model.ScanDecision;
import com.beem.TastyMap.scanability.port.ScanEligibilityPort;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/internal/scan-eligibility")
public class ScanEligibilityController {

    private final ScanEligibilityPort scanEligibilityPort;

    public ScanEligibilityController(ScanEligibilityPort scanEligibilityPort) {
        this.scanEligibilityPort = Objects.requireNonNull(scanEligibilityPort, "scanEligibilityPort must not be null");
    }

    @GetMapping
    public ResponseEntity<ScanDecision> checkEligibility(@Valid @ModelAttribute ScanEligibilityQuery query) {
        ScanDecision decision = scanEligibilityPort.evaluate(query.lat(), query.lng(), query.radiusMeters());
        return ResponseEntity.ok(decision);
    }
}
