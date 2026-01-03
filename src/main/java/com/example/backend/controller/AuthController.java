package com.example.backend.controller;

import com.example.backend.common.ResponseResult;
import com.example.backend.dto.CaptchaResponse;
import com.example.backend.dto.LoginRequest;
import com.example.backend.dto.LoginResponse;
import com.example.backend.security.JwtUtils;
import com.example.backend.service.CaptchaService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);
    
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final CaptchaService captchaService;

    @PostMapping("/login")
    public ResponseResult<LoginResponse> authenticateUser(@Validated @RequestBody LoginRequest loginRequest) {
        // 验证验证码
        if (!StringUtils.hasText(loginRequest.getCaptcha()) || !StringUtils.hasText(loginRequest.getCaptchaKey())) {
            return ResponseResult.error(400, "验证码或验证码键不能为空");
        }
        
        boolean isValidCaptcha;
        try {
            isValidCaptcha = captchaService.validateCaptcha(loginRequest.getCaptchaKey(), loginRequest.getCaptcha());
        } catch (Exception e) {
            logger.error("验证码验证失败: {}", e.getMessage());
            return ResponseResult.error(500, "验证码验证服务暂时不可用");
        }
        
        if (!isValidCaptcha) {
            return ResponseResult.error(400, "验证码错误或已过期");
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(authentication);
            String jwt = jwtUtils.generateJwtToken(authentication);

            UserDetails userDetails = (UserDetails) authentication.getPrincipal();
            List<String> roles = userDetails.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            LoginResponse response = new LoginResponse(jwt, userDetails.getUsername(), roles.toArray(new String[0]));
            return ResponseResult.success(response);
        } catch (Exception e) {
            logger.error("认证失败: {}", e.getMessage());
            return ResponseResult.error(401, "用户名或密码错误");
        }
    }

    @GetMapping("/captcha")
    public ResponseResult<CaptchaResponse> generateCaptcha() {
        String captchaKey = "captcha:" + UUID.randomUUID().toString();
        String captchaValue = captchaService.generateCaptcha(captchaKey);
        
        // 返回验证码键和验证码值（实际项目中应该只返回键，验证码值以图片形式返回）
        CaptchaResponse response = new CaptchaResponse(captchaKey, captchaValue);
        return ResponseResult.success(response);
    }

    @GetMapping("/me")
    public ResponseResult<Authentication> getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ResponseResult.success(authentication);
    }
}