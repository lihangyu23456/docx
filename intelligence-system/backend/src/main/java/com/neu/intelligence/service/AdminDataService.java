package com.neu.intelligence.service;

import com.neu.intelligence.dto.AdminDataDTO;

import java.util.List;
import java.util.Map;

public interface AdminDataService {
    Map<String, Long> getCounts();
    AdminDataDTO list(String resource, String keyword);
    int delete(String resource, List<Long> ids);
}
