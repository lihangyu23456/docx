package com.neu.intelligence.controller;

import com.neu.intelligence.dto.*;
import com.neu.intelligence.entity.IntelligenceAttachment;
import com.neu.intelligence.mapper.EntityMapper;
import com.neu.intelligence.mapper.EntityRelationMapper;
import com.neu.intelligence.mapper.IntelligenceAttachmentMapper;
import com.neu.intelligence.service.EntityService;
import com.neu.intelligence.service.ExtractService;
import com.neu.intelligence.service.GraphService;
import com.neu.intelligence.service.IntelligenceRecordService;
import com.neu.intelligence.service.SearchService;
import com.neu.intelligence.service.IntelligenceItemService;
import com.neu.intelligence.service.AdminDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@RestController
@RequestMapping("/api/intelligence")
public class IntelligenceController {

    @Autowired
    private ExtractService extractService;

    @Autowired
    private SearchService searchService;

    @Autowired
    private GraphService graphService;

    @Autowired
    private IntelligenceRecordService recordService;

    @Autowired
    private IntelligenceAttachmentMapper attachmentMapper;

    @Autowired
    private EntityMapper entityMapper;

    @Autowired
    private EntityRelationMapper relationMapper;

    @Autowired
    private EntityService entityService;

    @Autowired
    private IntelligenceItemService itemService;

    @Autowired
    private AdminDataService adminDataService;

    @PostMapping("/extract")
    public ResponseEntity<ApiResponse<ExtractResultDTO>> extract(@RequestParam("file") MultipartFile file) {
        try {
            ExtractResultDTO result = extractService.extractFromWord(file);
            return ResponseEntity.ok(ApiResponse.success(result));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Extraction failed: " + e.getMessage()));
        }
    }

    @PostMapping("/extract/batch")
    public ResponseEntity<ApiResponse<List<ExtractResultDTO>>> batchExtract(
            @RequestParam("files") List<MultipartFile> files) {
        try {
            List<ExtractResultDTO> results = extractService.batchExtract(files);
            return ResponseEntity.ok(ApiResponse.success(results));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Batch extraction failed: " + e.getMessage()));
        }
    }

    @PostMapping("/import")
    public ResponseEntity<ApiResponse<ExtractResultDTO>> importDocument(@RequestParam("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(ApiResponse.success(extractService.extractDocument(file)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Document import failed: " + e.getMessage()));
        }
    }

    @GetMapping("/records")
    public ResponseEntity<ApiResponse<List<SearchResultDTO>>> getRecords() {
        List<SearchResultDTO> searchResults = searchService.search("");
        return ResponseEntity.ok(ApiResponse.success(searchResults));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<SearchResultDTO>>> search(@RequestParam String keyword) {
        List<SearchResultDTO> results = searchService.search(keyword);
        return ResponseEntity.ok(ApiResponse.success(results));
    }

    @GetMapping("/items/search")
    public ResponseEntity<ApiResponse<List<IntelligenceItemDTO>>> searchItems(
            @RequestParam String keyword,
            @RequestParam(required = false) String type) {
        return ResponseEntity.ok(ApiResponse.success(itemService.search(keyword, type)));
    }

    @GetMapping("/items/{id}")
    public ResponseEntity<ApiResponse<IntelligenceItemDTO>> getItemDetail(@PathVariable Long id) {
        IntelligenceItemDTO detail = itemService.getDetail(id);
        if (detail == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(detail));
    }

    @GetMapping("/search/entity")
    public ResponseEntity<ApiResponse<List<SearchResultDTO>>> searchByEntity(
            @RequestParam String type,
            @RequestParam String value) {
        List<SearchResultDTO> results = searchService.searchByEntity(type, value);
        return ResponseEntity.ok(ApiResponse.success(results));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IntelligenceDetailDTO>> getDetail(@PathVariable Long id) {
        IntelligenceDetailDTO detail = recordService.getDetailById(id);
        if (detail == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(detail));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteRecord(@PathVariable Long id) {
        adminDataService.delete("records", List.of(id));
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @GetMapping("/graph")
    public ResponseEntity<ApiResponse<GraphDataDTO>> getGraph() {
        GraphDataDTO graph = graphService.getGraphData();
        return ResponseEntity.ok(ApiResponse.success(graph));
    }

    @GetMapping("/graph/{id}")
    public ResponseEntity<ApiResponse<GraphDataDTO>> getGraphByRecordId(@PathVariable Long id) {
        GraphDataDTO graph = graphService.getGraphDataByRecordId(id);
        return ResponseEntity.ok(ApiResponse.success(graph));
    }

    @GetMapping("/attachment/{id}/view")
    public ResponseEntity<Resource> viewAttachment(@PathVariable Long id) {
        IntelligenceAttachment attachment = attachmentMapper.selectById(id);
        if (attachment == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            Path filePath = Paths.get(attachment.getFilePath()).toAbsolutePath().normalize();
            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }

            Resource resource = new FileSystemResource(filePath);
            String contentType = guessContentType(attachment.getFileName(), attachment.getType());

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + attachment.getFileName() + "\"")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private String guessContentType(String fileName, String attachmentType) {
        if (fileName == null) {
            return "application/octet-stream";
        }
        String lowerName = fileName.toLowerCase();
        if (lowerName.endsWith(".png")) return "image/png";
        if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")) return "image/jpeg";
        if (lowerName.endsWith(".gif")) return "image/gif";
        if (lowerName.endsWith(".bmp")) return "image/bmp";
        if (lowerName.endsWith(".webp")) return "image/webp";
        if (lowerName.endsWith(".svg")) return "image/svg+xml";
        if (lowerName.endsWith(".pdf")) return "application/pdf";
        if (lowerName.endsWith(".csv")) return "text/csv";
        if (lowerName.endsWith(".xls") || lowerName.endsWith(".xlsx")) return "application/vnd.ms-excel";
        if ("image".equals(attachmentType)) return "image/jpeg";
        return "application/octet-stream";
    }

    @GetMapping("/entity/search")
    public ResponseEntity<ApiResponse<List<EntityDetailDTO>>> searchEntities(@RequestParam String keyword) {
        List<EntityDetailDTO> results = entityService.searchEntities(keyword);
        return ResponseEntity.ok(ApiResponse.success(results));
    }

    @GetMapping("/entity/{id}")
    public ResponseEntity<ApiResponse<EntityDetailDTO>> getEntityDetail(@PathVariable Long id) {
        EntityDetailDTO detail = entityService.getEntityDetail(id);
        if (detail == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(detail));
    }

    @GetMapping("/entity/{id}/graph")
    public ResponseEntity<ApiResponse<EntityGraphDTO>> getEntityGraph(
            @PathVariable Long id,
            @RequestParam(defaultValue = "5") int depth,
            @RequestParam(required = false) String type) {
        EntityGraphDTO graph = entityService.getEntityGraph(id, depth, type);
        if (graph == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(graph));
    }

    @PostMapping("/entity/reprocess")
    public ResponseEntity<ApiResponse<String>> reprocessAllRecords() {
        entityService.reprocessAllRecords();
        return ResponseEntity.ok(ApiResponse.success("Reprocessing started"));
    }

    @GetMapping("/dashboard/stats")
    public ResponseEntity<ApiResponse<DashboardStatsDTO>> getDashboardStats() {
        DashboardStatsDTO stats = new DashboardStatsDTO();
        stats.setTotalRecords(Long.valueOf(recordService.count()).intValue());
        stats.setTotalEntities(entityMapper.countAll());
        stats.setTotalRelations(relationMapper.countAll());
        stats.setTotalAttachments(Long.valueOf(attachmentMapper.selectCount(null)).intValue());
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    public static class ApiResponse<T> {
        private boolean success;
        private String message;
        private T data;

        public static <T> ApiResponse<T> success(T data) {
            ApiResponse<T> response = new ApiResponse<>();
            response.success = true;
            response.message = "success";
            response.data = data;
            return response;
        }

        public static <T> ApiResponse<T> error(String message) {
            ApiResponse<T> response = new ApiResponse<>();
            response.success = false;
            response.message = message;
            return response;
        }

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public T getData() { return data; }
        public void setData(T data) { this.data = data; }
    }
}
