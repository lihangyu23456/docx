package com.neu.intelligence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neu.intelligence.entity.Entity;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface EntityMapper extends BaseMapper<Entity> {

    @Select("SELECT * FROM entities WHERE name = #{name} AND type = #{type} LIMIT 1")
    Entity findByNameAndType(@Param("name") String name, @Param("type") String type);

    @Select("SELECT * FROM entities WHERE name = #{name}")
    List<Entity> findByName(@Param("name") String name);

    @Select("SELECT * FROM entities WHERE name LIKE CONCAT('%', #{keyword}, '%') OR type = #{keyword} LIMIT 50")
    List<Entity> searchByKeyword(@Param("keyword") String keyword);

    @Select("SELECT * FROM entities WHERE type = #{type} ORDER BY frequency DESC LIMIT 50")
    List<Entity> findByType(@Param("type") String type);

    @Update("UPDATE entities SET frequency = frequency + 1, last_seen = NOW() WHERE id = #{id}")
    void incrementFrequency(@Param("id") Long id);

    @Update("UPDATE entities SET frequency = #{frequency}, last_seen = NOW() WHERE id = #{id}")
    void updateFrequency(@Param("id") Long id, @Param("frequency") int frequency);

    @Select("SELECT COUNT(*) FROM entities")
    int countAll();
}
