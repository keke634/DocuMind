package com.rag.ragweb.repository;

import com.rag.ragweb.pojo.KnowledgeChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {
    /**
     * 单文档内向量相似度检索
     *
     * @param documentId   文档ID（匹配数据库knowledge_chunk表的document_id字段，类型bigint）
     * @param targetVector 用户提问生成的向量（float[]，维度需和数据库vector字段一致）
     * @return 该文档下与提问最相似的前10条知识库片段
     */
    @Query(
            value = "select * from knowledge_chunk where document_id=:documentId " +
                    "order by vector <=> CAST(:targetVector AS vector) LIMIT 10",
            nativeQuery = true
    )
    List<KnowledgeChunk> findChunkByDocumentId(
            @Param("documentId") Long documentId,
            @Param("targetVector") String targetVector
    );
}