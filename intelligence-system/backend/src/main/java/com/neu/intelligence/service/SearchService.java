package com.neu.intelligence.service;

import com.neu.intelligence.dto.SearchResultDTO;
import com.neu.intelligence.dto.GraphDataDTO;
import java.util.List;

public interface SearchService {
    List<SearchResultDTO> search(String keyword);
    List<SearchResultDTO> searchByEntity(String entityType, String entityValue);
}
