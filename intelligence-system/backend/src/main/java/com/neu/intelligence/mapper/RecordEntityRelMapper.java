package com.neu.intelligence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neu.intelligence.entity.Entity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface RecordEntityRelMapper {

    @Insert("INSERT IGNORE INTO record_entity_rel (record_id, entity_id) VALUES (#{recordId}, #{entityId})")
    void insertRelation(@Param("recordId") Long recordId, @Param("entityId") Long entityId);

    @Select("SELECT entity_id FROM record_entity_rel WHERE record_id = #{recordId}")
    List<Long> findEntityIdsByRecordId(@Param("recordId") Long recordId);

    @Select("SELECT record_id FROM record_entity_rel WHERE entity_id = #{entityId}")
    List<Long> findRecordIdsByEntityId(@Param("entityId") Long entityId);

    @Select("SELECT COUNT(DISTINCT record_id) FROM record_entity_rel WHERE entity_id = #{entityId}")
    int countRecordsByEntityId(@Param("entityId") Long entityId);

    @Select("<script>"
            + "SELECT rer.record_id, e.name as entity_name, e.type as entity_type "
            + "FROM record_entity_rel rer "
            + "JOIN entities e ON rer.entity_id = e.id "
            + "WHERE rer.record_id IN "
            + "<foreach collection='recordIds' item='id' open='(' separator=',' close=')'>"
            + "#{id}"
            + "</foreach>"
            + " ORDER BY rer.record_id"
            + "</script>")
    List<Map<String, Object>> findEntityInfoByRecordIds(@Param("recordIds") List<Long> recordIds);
}
