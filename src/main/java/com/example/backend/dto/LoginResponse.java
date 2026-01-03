package com.example.backend.dto;

import lombok.Data;

@Data
public class LoginResponse {

    private String token;
    private String type = "Bearer";
    private String username;
    private String[] roles;

    public LoginResponse(String token, String username, String[] roles) {
        this.token = token;
        this.username = username;
        this.roles = roles;
    }

    // 保留原有构造函数，但可以考虑使用统一的ResponseResult
    public static LoginResponse of(String token, String username, String[] roles) {
        return new LoginResponse(token, username, roles);
    }
}