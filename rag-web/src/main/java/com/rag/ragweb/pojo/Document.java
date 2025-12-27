package com.rag.ragweb.pojo;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "document")  // 确保表名一致
@Data
public class Document {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 根据实际数据库字段调整注解
    @Column(name = "name")  // 假设数据库字段名是name
    private String name;

    @Column(name = "original_name")  // 数据库字段名
    private String originalName;

    @Column(name = "file_path")
    private String filePath;

    @Column(name = "file_type")
    private String fileType;

    @Column(name = "create_time")
    private LocalDateTime createTime;

    @Column(name = "update_time")
    private LocalDateTime updateTime;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "status")
    private Integer status;

    @Column(name = "text_content")
    private String textContent;

    @Column(name = "user_uuid")
    private UUID userUUID;
}
