package com.beem.TastyMap.interaction.controller;

import com.beem.TastyMap.interaction.dto.BatchTrackInteractionRequest;
import com.beem.TastyMap.interaction.dto.TrackInteractionRequest;
import com.beem.TastyMap.interaction.service.InteractionTrackingService;
import jakarta.validation.Valid;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/interactions")
public class InteractionController {

    private static final Logger log = LoggerFactory.getLogger(InteractionController.class);

    private final InteractionTrackingService interactionTrackingService;

    public InteractionController(InteractionTrackingService interactionTrackingService) {
        this.interactionTrackingService = interactionTrackingService;
    }

    @PostMapping
    public ResponseEntity<Void> trackInteraction(
            Authentication authentication,
            @Valid @RequestBody TrackInteractionRequest request
    ) {
        Long userId = extractUserId(authentication);
        interactionTrackingService.trackInteractionAsync(userId, request);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/batch")
    public ResponseEntity<Void> trackInteractionsBatch(
            Authentication authentication,
            @Valid @RequestBody BatchTrackInteractionRequest request
    ) {
        Long userId = extractUserId(authentication);
        interactionTrackingService.trackInteractionsBatchAsync(userId, List.copyOf(request.events()));
        return ResponseEntity.accepted().build();
    }

    private Long extractUserId(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Long)) {
            log.warn("Rejected interaction tracking request due to missing or non-Long authentication principal");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user principal is required");
        }
        return (Long) authentication.getPrincipal();
    }
}
