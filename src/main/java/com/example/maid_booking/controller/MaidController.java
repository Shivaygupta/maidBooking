package com.example.maid_booking.controller;

import com.example.maid_booking.dto.AvailabilityWindowRequest;
import com.example.maid_booking.dto.MaidRegistrationRequest;
import com.example.maid_booking.dto.SearchRequest;
import com.example.maid_booking.model.Maid;
import com.example.maid_booking.service.MaidSearchService;
import com.example.maid_booking.service.MaidService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/maids")
@RequiredArgsConstructor
public class MaidController {
    private final MaidService maidService;
    private final MaidSearchService maidSearchService;

    @PostMapping
    public ResponseEntity<Maid> registerMaid(@RequestBody MaidRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(maidService.registerMaid(request));
    }

    @PostMapping("/{maidId}/availability")
    public ResponseEntity<Maid> addAvailability(
            @PathVariable String maidId,
            @RequestBody AvailabilityWindowRequest request
    ) {
        return ResponseEntity.ok(maidService.addAvailabilityWindow(maidId, request));
    }

    @GetMapping("/{maidId}")
    public ResponseEntity<Maid> getMaid(@PathVariable String maidId) {
        return ResponseEntity.ok(maidService.getMaid(maidId));
    }

    @PostMapping("/search")
    public ResponseEntity<List<Maid>> searchMaids(@RequestBody SearchRequest request) {
        return ResponseEntity.ok(maidSearchService.search(request));
    }
}
