package com.example.backend.dto;

import lombok.Data;

@Data
public class CaptchaResponse {
    private String captchaKey;
    private String captchaValue; // 仅用于演示，实际应用中不应返回验证码值
    
    public CaptchaResponse(String captchaKey, String captchaValue) {
        this.captchaKey = captchaKey;
        this.captchaValue = captchaValue;
    }
}