package com.neu.intelligence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neu.intelligence.entity.IntelligenceItem;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface IntelligenceItemMapper extends BaseMapper<IntelligenceItem> {
    @Insert("INSERT IGNORE INTO intelligence_item_entities (item_id, name, type) VALUES (#{itemId}, #{name}, #{type})")
    void insertEntity(@Param("itemId") Long itemId, @Param("name") String name, @Param("type") String type);

    @Select("SELECT name, type FROM intelligence_item_entities WHERE item_id = #{itemId} ORDER BY type, name")
    List<Map<String, Object>> findEntities(@Param("itemId") Long itemId);

    @Select("<script>"
            + "SELECT i.*, "
            + "COALESCE((SELECT MIN(CASE WHEN p.name = #{keyword} THEN 0 "
            + "WHEN p.name LIKE CONCAT(#{keyword}, '%') THEN 1 ELSE 2 END) "
            + "FROM intelligence_item_entities p WHERE p.item_id = i.id), 2) AS entity_priority, "
            + "MATCH(i.event, i.event_detail, i.summary, i.evidence) AGAINST(#{keyword} IN NATURAL LANGUAGE MODE) AS relevance "
            + "FROM intelligence_items i "
            + "WHERE ((#{type} IS NULL OR #{type} = '') AND (#{keyword} = '' "
            + "OR EXISTS (SELECT 1 FROM intelligence_item_entities matched "
            + "WHERE matched.item_id = i.id AND matched.name LIKE CONCAT('%', #{keyword}, '%')) "
            + "OR i.location LIKE CONCAT('%', #{keyword}, '%') "
            + "OR i.time_value LIKE CONCAT('%', #{keyword}, '%') "
            + "OR i.event LIKE CONCAT('%', #{keyword}, '%') "
            + "OR i.event_detail LIKE CONCAT('%', #{keyword}, '%') "
            + "OR i.summary LIKE CONCAT('%', #{keyword}, '%') "
            + "OR i.evidence LIKE CONCAT('%', #{keyword}, '%') "
            + "OR MATCH(i.event, i.event_detail, i.summary, i.evidence) AGAINST(#{keyword} IN NATURAL LANGUAGE MODE))) "
            + "OR ((#{type} IS NOT NULL AND #{type} &lt;&gt; '') "
            + "AND EXISTS (SELECT 1 FROM intelligence_item_entities typed "
            + "WHERE typed.item_id = i.id AND typed.type = #{type} "
            + "AND typed.name LIKE CONCAT('%', #{keyword}, '%'))) "
            + "ORDER BY entity_priority ASC, relevance DESC, i.created_at DESC, i.item_order ASC LIMIT #{limit}"
            + "</script>")
    List<IntelligenceItem> search(@Param("keyword") String keyword, @Param("type") String type,
                                  @Param("limit") int limit);

    @Select("SELECT DISTINCT i.record_id, iie.name AS entity_name, iie.type AS entity_type "
            + "FROM intelligence_items i JOIN intelligence_item_entities iie ON iie.item_id = i.id "
            + "ORDER BY i.record_id, iie.type, iie.name")
    List<Map<String, Object>> findRecordEntityLinks();
}
