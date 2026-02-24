package com.company.kb.document.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.kb.document.entity.Document;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DocumentMapper extends BaseMapper<Document> {

    /**
     * 带权限过滤的文档查询
     * 权限前置：只返回用户有权访问的文档
     */
    @Select("""
        SELECT * FROM kb_document 
        WHERE deleted = 0 
          AND status = 1
          AND permission_level <= #{maxLevel}
          AND (#{categoryIds} IS NULL OR category_id IN (${categoryIds}))
        ORDER BY update_time DESC
        LIMIT #{offset}, #{size}
    """)
    List<Document> selectWithPermission(@Param("maxLevel") int maxLevel,
                                         @Param("categoryIds") String categoryIds,
                                         @Param("offset") int offset,
                                         @Param("size") int size);
}
