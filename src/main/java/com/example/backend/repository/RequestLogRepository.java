package com.example.backend.repository;

import com.example.backend.entity.RequestLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface RequestLogRepository extends JpaRepository<RequestLog, Long> {
    // 根据用户ID查询请求日志
    List<RequestLog> findByUserId(Long userId);

    // 根据URI查询请求日志
    List<RequestLog> findByUri(String uri);

    // 分页查询所有请求日志
    Page<RequestLog> findAll(Pageable pageable);

    // 根据用户名查询请求日志
    List<RequestLog> findByUsername(String username);

    // 根据时间范围查询请求日志
    List<RequestLog> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    // 根据用户ID和时间范围查询请求日志
    List<RequestLog> findByUserIdAndCreatedAtBetween(Long userId, LocalDateTime start, LocalDateTime end);

    // 根据URI和时间范围查询请求日志
    List<RequestLog> findByUriAndCreatedAtBetween(String uri, LocalDateTime start, LocalDateTime end);

    // 查询最近的请求日志
    @Query("SELECT r FROM RequestLog r ORDER BY r.createdAt DESC")
    List<RequestLog> findTop100ByOrderByCreatedAtDesc(Pageable pageable);
    
    // 根据响应内容查询日志
    List<RequestLog> findByResponseContentContaining(String content);
}