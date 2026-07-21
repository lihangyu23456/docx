package com.neu.intelligence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neu.intelligence.entity.EntityRelation;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Mapper;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface EntityRelationMapper extends BaseMapper<EntityRelation> {

    @Select("SELECT * FROM entity_relations WHERE entity_id_from = #{entityId} OR entity_id_to = #{entityId}")
    List<EntityRelation> findByEntityId(@Param("entityId") Long entityId);

    @Select("SELECT * FROM entity_relations WHERE entity_id_from = #{entityId} OR entity_id_to = #{entityId} LIMIT #{limit}")
    List<EntityRelation> findByEntityIdWithLimit(@Param("entityId") Long entityId, @Param("limit") int limit);

    @Select("SELECT * FROM entity_relations WHERE entity_id_from = #{fromId} AND entity_id_to = #{toId} AND relation_type = #{type} LIMIT 1")
    EntityRelation findByFromAndToAndType(@Param("fromId") Long fromId, @Param("toId") Long toId, @Param("type") String type);

    @Select("SELECT er.* FROM entity_relations er " +
            "WHERE (er.entity_id_from = #{entityId} OR er.entity_id_to = #{entityId}) " +
            "AND er.relation_type = #{relationType}")
    List<EntityRelation> findByEntityIdAndType(@Param("entityId") Long entityId, @Param("relationType") String relationType);

    @Update("UPDATE entity_relations SET evidence_count = evidence_count + 1, " +
            "confidence = GREATEST(confidence, #{confidence}) WHERE id = #{id}")
    void incrementEvidenceCount(@Param("id") Long id, @Param("confidence") BigDecimal confidence);

    @Select("SELECT * FROM entity_relations ORDER BY evidence_count DESC LIMIT 100")
    List<EntityRelation> findTopRelations();

    @Select("SELECT COUNT(*) FROM entity_relations")
    int countAll();
}
