package com.neu.intelligence.service;

import com.neu.intelligence.dto.GraphDataDTO;

public interface GraphService {
    GraphDataDTO getGraphData();
    GraphDataDTO getGraphDataByRecordId(Long recordId);
}
