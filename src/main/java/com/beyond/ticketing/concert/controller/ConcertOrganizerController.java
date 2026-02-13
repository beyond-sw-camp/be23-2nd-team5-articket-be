package com.beyond.ticketing.concert.controller;

import com.beyond.ticketing.concert.dtos.ConcertOrganizerCreateDto;
import com.beyond.ticketing.concert.service.ConcertOrganizerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/organizer/concerts")
public class ConcertOrganizerController {
    private final ConcertOrganizerService concertOrganizerService;

    @Autowired
    public ConcertOrganizerController(ConcertOrganizerService concertOrganizerService) {
        this.concertOrganizerService = concertOrganizerService;
    }

    @PostMapping("/create")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<Void> create(
            @AuthenticationPrincipal String principal,
            @Valid @RequestBody ConcertOrganizerCreateDto dto
    ) {
        concertOrganizerService.save(principal, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(null);
    }
}
