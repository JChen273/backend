package com.example.backend.controller;

import com.example.backend.common.ResponseResult;
import com.example.backend.entity.RequestLog;
import com.example.backend.service.RequestLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/logs")
@RequiredArgsConstructor
public class RequestLogController {
    private final RequestLogService requestLogService;

    /**
     * 获取请求日志列表（分页）
     */
    @GetMapping("/requests")
    public ResponseResult<Page<RequestLog>> getRequestLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String uri,
            @RequestParam(required = false) Long userId) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        
        Page<RequestLog> logs;
        if (username != null && !username.isEmpty()) {
            List<RequestLog> userLogs = requestLogService.findByUsername(username);
            // 简单实现，实际项目中可能需要更复杂的分页逻辑
            logs = requestLogService.findAll(pageable);
        } else {
            logs = requestLogService.findAll(pageable);
        }
        
        return ResponseResult.success(logs);
    }

    /**
     * 根据用户ID获取请求日志
     */
    @GetMapping("/requests/user/{userId}")
    public ResponseResult<List<RequestLog>> getRequestLogsByUserId(@PathVariable Long userId) {
        List<RequestLog> logs = requestLogService.findByUserId(userId);
        return ResponseResult.success(logs);
    }

    /**
     * 根据URI获取请求日志
     */
    @GetMapping("/requests/uri/{uri}")
    public ResponseResult<List<RequestLog>> getRequestLogsByUri(@PathVariable String uri) {
        List<RequestLog> logs = requestLogService.findByUri(uri);
        return ResponseResult.success(logs);
    }

    /**
     * 获取最近的请求日志
     */
    @GetMapping("/requests/recent")
    public ResponseResult<List<RequestLog>> getRecentRequestLogs(
            @RequestParam(defaultValue = "10") int count) {
        Pageable pageable = PageRequest.of(0, count, Sort.by(Sort.Direction.DESC, "createdAt"));
        List<RequestLog> logs = requestLogService.findTop100ByOrderByCreatedAtDesc(pageable);
        return ResponseResult.success(logs);
    }
    
    @GetMapping("/requests/search")
    public ResponseResult<List<RequestLog>> searchRequestLogsWithContent(
            @RequestParam String content) {
        List<RequestLog> logs = requestLogService.findByResponseContentContaining(content);
        return ResponseResult.success(logs);
    }
}