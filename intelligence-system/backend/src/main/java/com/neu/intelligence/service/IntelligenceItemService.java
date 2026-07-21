package com.neu.intelligence.service;

import com.neu.intelligence.dto.IntelligenceItemDTO;

import java.util.List;

public interface IntelligenceItemService {
    List<IntelligenceItemDTO> search(String keyword, String type);
    IntelligenceItemDTO getDetail(Long itemId);
    List<IntelligenceItemDTO> listByRecordId(Long recordId);
}
