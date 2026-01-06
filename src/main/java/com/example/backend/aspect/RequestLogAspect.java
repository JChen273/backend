package com.example.backend.aspect;

import com.example.backend.common.ResponseResult;
import com.example.backend.entity.RequestLog;
import com.example.backend.entity.User;
import com.example.backend.repository.UserRepository;
import com.example.backend.service.RequestLogService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * 请求日志切面类
 * 用于记录系统中所有控制器方法的请求日志，包括请求参数、响应结果、执行时间等信息
 */
@Aspect
@Component
@RequiredArgsConstructor
public class RequestLogAspect {
    private static final Logger logger = LoggerFactory.getLogger(RequestLogAspect.class);
    private final RequestLogService requestLogService;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 环绕通知方法，用于记录请求日志
     * 拦截所有控制器方法的执行，记录请求相关信息并保存到数据库
     *
     * @param joinPoint 连接点对象，代表被拦截的方法
     * @return 原方法的执行结果
     * @throws Throwable 原方法可能抛出的异常
     */
    @Around("execution(* com.example.backend.controller..*(..)) && " +
            "!execution(* com.example.backend.controller.RequestLogController.*(..))")
    public Object logRequest(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        // 获取HTTP请求信息
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = null;
        if (attributes != null) {
            request = attributes.getRequest();
        }

        // 创建请求日志对象
        RequestLog requestLog = new RequestLog();

        // 设置请求时间
        requestLog.setCreatedAt(LocalDateTime.now());

        // 设置URI和HTTP方法
        if (request != null) {
            requestLog.setUri(request.getRequestURI());
            requestLog.setMethod(request.getMethod());
            requestLog.setIpAddress(getClientIpAddress(request));
        }

        // 设置用户信息
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() &&
            !"anonymousUser".equals(authentication.getPrincipal())) {
            String username = authentication.getName();
            requestLog.setUsername(username);

            // 通过用户名查找用户ID
            try {
                User user = userRepository.findByUsername(username).orElse(null);
                if (user != null) {
                    requestLog.setUserId(user.getId());
                }
            } catch (Exception e) {
                logger.warn("无法获取用户信息: {}", e.getMessage());
            }
        }

        // 记录请求参数
        String parameters = getParametersAsString(joinPoint);
        requestLog.setParameters(parameters);

        Object result = null;
        int statusCode = 200; // 默认状态码

        try {
            // 执行原方法
            result = joinPoint.proceed();
            // 如果成功，保持默认状态码200
            statusCode = 200;
        } catch (Throwable throwable) {
            // 如果出现异常，设置错误状态码
            statusCode = 500;
            throw throwable;
        } finally {
            // 计算响应时间
            long endTime = System.currentTimeMillis();
            long responseTime = endTime - startTime;
            requestLog.setResponseTime(responseTime);
            requestLog.setStatusCode(statusCode);

            // 记录响应数据
            try {
                String responseContent = getResponseAsString(result);
                // 限制响应内容长度，避免数据库字段过长
                if (responseContent != null && responseContent.length() > 2000) {
                    responseContent = responseContent.substring(0, 2000) + "... [响应内容被截断]";
                }
                requestLog.setResponseContent(responseContent);
            } catch (Exception e) {
                logger.warn("序列化响应内容失败: {}", e.getMessage());
            }

            // 保存日志到数据库
            try {
                requestLogService.save(requestLog);
            } catch (Exception e) {
                logger.error("保存请求日志失败: {}", e.getMessage(), e);
            }
        }

        return result;
    }

    /**
     * 将方法参数转换为JSON字符串格式
     * 用于记录请求参数信息
     *
     * @param joinPoint 连接点对象，包含方法参数信息
     * @return 参数的JSON字符串表示
     */
    private String getParametersAsString(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return "{}";
        }

        Map<String, Object> paramsMap = new HashMap<>();

        // 获取方法参数名（如果使用了Spring的ParameterNameDiscoverer）
        String[] paramNames = null;

        // 简单地将参数转换为字符串表示
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg != null) {
                // 跳过HttpServletRequest, HttpServletResponse等对象
                if (arg instanceof HttpServletRequest) {
                    continue;
                }

                String paramName = "param" + i; // 简单使用索引作为参数名
                paramsMap.put(paramName, arg);
            }
        }

        try {
            return objectMapper.writeValueAsString(paramsMap);
        } catch (JsonProcessingException e) {
            logger.error("序列化请求参数失败: {}", e.getMessage());
            return paramsMap.toString();
        }
    }

    /**
     * 获取客户端真实IP地址
     * 通过检查X-Forwarded-For和X-Real-IP请求头来获取真实IP
     *
     * @param request HTTP请求对象
     * @return 客户端IP地址
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            // 处理多个IP地址的情况，取第一个非unknown的有效IP地址
            int index = xForwardedFor.indexOf(",");
            if (index != -1) {
                return xForwardedFor.substring(0, index);
            } else {
                return xForwardedFor;
            }
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    /**
     * 将响应结果转换为字符串格式
     * 用于记录响应内容信息
     *
     * @param result 响应结果对象
     * @return 响应内容的字符串表示
     */
    private String getResponseAsString(Object result) {
        if (result == null) {
            return "{}";
        }

        try {
            // 如果是ResponseResult类型，提取data部分
            if (result instanceof ResponseResult) {
                Object data = ((ResponseResult<?>) result).getData();
                return objectMapper.writeValueAsString(data);
            }

            return objectMapper.writeValueAsString(result);
        } catch (JsonProcessingException e) {
            logger.error("序列化响应内容失败: {}", e.getMessage());
            return result.toString();
        }
    }
}
