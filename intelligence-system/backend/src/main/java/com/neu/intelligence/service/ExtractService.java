package com.neu.intelligence.service;

import com.neu.intelligence.dto.ExtractResultDTO;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface ExtractService {
    ExtractResultDTO extractDocument(MultipartFile file);
    ExtractResultDTO extractFromWord(MultipartFile file);
    List<ExtractResultDTO> batchExtract(List<MultipartFile> files);
}
