package com.neu.intelligence.service;

import com.neu.intelligence.entity.IntelligenceRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.neu.intelligence.dto.IntelligenceDetailDTO;

public interface IntelligenceRecordService extends IService<IntelligenceRecord> {
    IntelligenceDetailDTO getDetailById(Long id);
}
