package com.neu.intelligence.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.neu.intelligence.dto.IntelligenceDetailDTO;
import com.neu.intelligence.dto.AttachmentDTO;
import com.neu.intelligence.entity.IntelligenceAttachment;
import com.neu.intelligence.entity.IntelligenceRecord;
import com.neu.intelligence.mapper.IntelligenceAttachmentMapper;
import com.neu.intelligence.mapper.IntelligenceRecordMapper;
import com.neu.intelligence.service.IntelligenceRecordService;
import com.neu.intelligence.service.IntelligenceItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class IntelligenceRecordServiceImpl extends ServiceImpl<IntelligenceRecordMapper, IntelligenceRecord>
        implements IntelligenceRecordService {

    @Autowired
    private IntelligenceAttachmentMapper attachmentMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private IntelligenceItemService itemService;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Override
    public IntelligenceDetailDTO getDetailById(Long id) {
        IntelligenceRecord record = this.getById(id);
        if (record == null) {
            return null;
        }

        IntelligenceDetailDTO dto = new IntelligenceDetailDTO();
        dto.setId(record.getId());
        dto.setSourceFile(record.getSourceFile());
        dto.setRawText(record.getRawText());
        dto.setEvent(record.getEvent());
        dto.setEventDetail(record.getEventDetail());
        dto.setSummary(record.getSummary());
        dto.setLocation(record.getLocation());
        dto.setTimeValue(record.getTimeValue());
        dto.setDocumentType(record.getDocumentType());
        dto.setParseStatus(record.getParseStatus());
        dto.setParseError(record.getParseError());

        try {
            List<String> persons = objectMapper.readValue(record.getPersons(), ArrayList.class);
            dto.setPersons(persons);
        } catch (Exception e) {
            dto.setPersons(new ArrayList<>());
        }

        QueryWrapper<IntelligenceAttachment> wrapper = new QueryWrapper<>();
        wrapper.eq("record_id", id);
        List<IntelligenceAttachment> attachments = attachmentMapper.selectList(wrapper);

        List<AttachmentDTO> attachmentDTOs = new ArrayList<>();
        for (IntelligenceAttachment att : attachments) {
            AttachmentDTO attDto = new AttachmentDTO();
            attDto.setId(att.getId());
            attDto.setItemId(att.getItemId());
            attDto.setType(att.getType());
            attDto.setFileName(att.getFileName());
            attDto.setRelatedEntity(att.getRelatedEntity());
            attDto.setSourceLocator(att.getSourceLocator());
            attDto.setFileUrl(contextPath + "/api/intelligence/attachment/" + att.getId() + "/view");
            attachmentDTOs.add(attDto);
        }
        dto.setAttachments(attachmentDTOs);
        dto.setItems(itemService.listByRecordId(id));

        return dto;
    }
}
