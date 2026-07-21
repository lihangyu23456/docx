package com.neu.intelligence.controller;

import com.neu.intelligence.dto.AdminDataDTO;
import com.neu.intelligence.dto.AdminDeleteRequestDTO;
import com.neu.intelligence.service.AdminDataService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/data")
public class AdminDataController {
    private final AdminDataService adminDataService;

    public AdminDataController(AdminDataService adminDataService) {
        this.adminDataService = adminDataService;
    }

    @GetMapping("/counts")
    public ResponseEntity<IntelligenceController.ApiResponse<Map<String, Long>>> counts() {
        return ResponseEntity.ok(IntelligenceController.ApiResponse.success(adminDataService.getCounts()));
    }

    @GetMapping("/{resource}")
    public ResponseEntity<IntelligenceController.ApiResponse<AdminDataDTO>> list(
            @PathVariable String resource,
            @RequestParam(defaultValue = "") String keyword) {
        return ResponseEntity.ok(IntelligenceController.ApiResponse.success(adminDataService.list(resource, keyword)));
    }

    @DeleteMapping("/{resource}")
    public ResponseEntity<IntelligenceController.ApiResponse<Map<String, Integer>>> delete(
            @PathVariable String resource,
            @Valid @RequestBody AdminDeleteRequestDTO request) {
        int deleted = adminDataService.delete(resource, request.getIds());
        return ResponseEntity.ok(IntelligenceController.ApiResponse.success(Map.of("deleted", deleted)));
    }
}
