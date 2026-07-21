package com.neu.intelligence.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/intelligence/fusion")
public class FusionController {

    @PostMapping
    public ResponseEntity<IntelligenceController.ApiResponse<Object>> fusion(
            @RequestBody Object fusionRequest) {
        return ResponseEntity.ok(
                IntelligenceController.ApiResponse.error("Fusion API not implemented yet - reserved for third-party integration"));
    }

    @GetMapping("/result/{id}")
    public ResponseEntity<IntelligenceController.ApiResponse<Object>> getFusionResult(
            @PathVariable Long id) {
        return ResponseEntity.ok(
                IntelligenceController.ApiResponse.error("Fusion API not implemented yet - reserved for third-party integration"));
    }
}
