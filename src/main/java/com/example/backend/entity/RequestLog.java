package com.example.backend.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 请求日志实体类
 */
@Entity
@Table(name = "request_logs")
@EntityListeners(AuditingEntityListener.class)
@Data
public class RequestLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = true)
    private Long userId;

    @Column(name = "username", length = 100)
    private String username;

    @Column(name = "uri", length = 500)
    private String uri;

    @Column(name = "method", length = 10)
    private String method;

    @Column(name = "parameters", length = 2000)
    private String parameters;

    @Column(name = "response_time")
    private Long responseTime; // 响应时间，单位毫秒

    @Column(name = "status_code")
    private Integer statusCode;

    @CreatedDate
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "response_content", length = 2000)
    private String responseContent;

    // 用于JSON序列化参数
    public void setParametersFromObject(Object params) {
        if (params != null) {
            this.parameters = params.toString();
        }
    }

    public String getFormattedCreatedAt() {
        if (createdAt != null) {
            return createdAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        }
        return null;
    }
}