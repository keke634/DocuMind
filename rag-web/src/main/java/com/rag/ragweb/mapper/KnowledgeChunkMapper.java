package com.rag.ragweb.mapper;

import com.rag.ragweb.pojo.KnowledgeChunk;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.UUID;

@Mapper
public interface KnowledgeChunkMapper {
    List<KnowledgeChunk> findChunkByUserUUID(
            @Param("userUUID") UUID userUUID, @Param("targetVector") String targetVector
    );
}
