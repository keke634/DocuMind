package com.itheima.ragcommon.pojo;


import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;
    @Column(name = "username", nullable = false, unique = true, length = 25)
    private String userName;
    @Column(name = "name", nullable = false, length = 50)
    private String name;
    @Column(name = "password", nullable = false)
    private String password;
    @Column(name = "email", length = 100, unique = true)
    private String email;
    @Column(name = "phone", length = 11, unique = true)
    private String phone;
    @Column(name = "status")
    private Integer status = 1;
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createTime;
    @Column(name = "update_time")
    private LocalDateTime updateTime;
    //    insertable = false代表不向这个字段插入值，使用数据库的默认值，因为我数据库对这个字段设置了默认值会自动生成uuid，后端不用传入值
    @Column(name = "uuid", columnDefinition = "uuid", insertable = false) // 明确数据库字段类型
    private UUID userUUID;
}
