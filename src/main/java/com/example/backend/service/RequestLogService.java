package com.example.backend.service;

import com.example.backend.entity.RequestLog;
import com.example.backend.repository.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RequestLogService {
    private final RequestLogRepository requestLogRepository;

    @Transactional
    public RequestLog save(RequestLog requestLog) {
        return requestLogRepository.save(requestLog);
    }

    @Transactional(readOnly = true)
    public List<RequestLog> findByUserId(Long userId) {
        return requestLogRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<RequestLog> findByUri(String uri) {
        return requestLogRepository.findByUri(uri);
    }

    @Transactional(readOnly = true)
    public Page<RequestLog> findAll(Pageable pageable) {
        return requestLogRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public List<RequestLog> findByUsername(String username) {
        return requestLogRepository.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public List<RequestLog> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end) {
        return requestLogRepository.findByCreatedAtBetween(start, end);
    }

    @Transactional(readOnly = true)
    public List<RequestLog> findByUserIdAndCreatedAtBetween(Long userId, LocalDateTime start, LocalDateTime end) {
        return requestLogRepository.findByUserIdAndCreatedAtBetween(userId, start, end);
    }

    @Transactional(readOnly = true)
    public List<RequestLog> findTop100ByOrderByCreatedAtDesc(Pageable pageable) {
        return requestLogRepository.findTop100ByOrderByCreatedAtDesc(pageable);
    }
    
    @Transactional(readOnly = true)
    public List<RequestLog> findByResponseContentContaining(String content) {
        return requestLogRepository.findByResponseContentContaining(content);
    }
}