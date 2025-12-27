package com.rag.ragweb.dto;


import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class LoginResponse {
    private Integer id;
    private String username;
    private String email;
    private String phone;
    private String name;
    private String token;
    private LocalDateTime loginTime;
    private UUID userUUID;
}
