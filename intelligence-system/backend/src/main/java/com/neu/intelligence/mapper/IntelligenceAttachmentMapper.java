package com.neu.intelligence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neu.intelligence.entity.IntelligenceAttachment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface IntelligenceAttachmentMapper extends BaseMapper<IntelligenceAttachment> {

    @Select("<script>"
            + "SELECT record_id, COUNT(*) as cnt FROM intelligence_attachments "
            + "WHERE record_id IN "
            + "<foreach collection='recordIds' item='id' open='(' separator=',' close=')'>"
            + "#{id}"
            + "</foreach>"
            + " GROUP BY record_id"
            + "</script>")
    List<Map<String, Object>> countByRecordIds(@Param("recordIds") List<Long> recordIds);
}
