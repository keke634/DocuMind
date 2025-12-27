package com.rag.ragweb.pojo;


import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

//知识库片段表
@Entity
@Data
@Table(name = "knowledge_chunk")
public class KnowledgeChunk {
    @Id
    //根据表生成器来生成
    @GeneratedValue(strategy = GenerationType.TABLE, generator = "knowledge_chunk_id_generator")
    //表生成器
    @TableGenerator(
            //这里就是设置一张表，表里面有个值代表结束值+1，然后那这一批数据的id的起始值就是结束值-50
            //表生成器名
            name = "knowledge_chunk_id_generator",
            //对应数据库的表名
            table = "id_generator",
            //主键字段名
            pkColumnName = "gen_name",
            //另一列的段名,这里是代表结束值+1
            valueColumnName = "gen_value",
            //主键的值为knowledge_chunk_id
            pkColumnValue = "knowledge_chunk_id",
            //步长
            allocationSize = 50
    )
    private Long id;

    @Column(name = "document_id", nullable = false)
    private Long documentId;

    @Column(name = "chunk_index", nullable = false)
    private Integer chunkIndex;//片段序列号

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "vector", columnDefinition = "vector(512)")
    @JdbcTypeCode(SqlTypes.ARRAY)
    private double[] vector;  // 存储向量数据的JSON字符串

    @Column(name = "metadata", columnDefinition = "jsonb")
    @JdbcTypeCode(SqlTypes.JSON)
    private String metadata;  // JSON格式的元数据

    @Column(name = "similarity_score")
    private Double similarityScore;  // 相似度分数（检索时使用）

    @Column(name = "create_time")
    private LocalDateTime createTime;

    @Column(name = "is_valid", columnDefinition = "smallint")
    private Integer is_valid;

    @Column(name = "user_uuid")
    private UUID userUUID;
}
