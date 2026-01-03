package com.example.backend.controller;

import com.example.backend.common.ResponseResult;
import com.example.backend.entity.User;
import com.example.backend.repository.UserRepository;
import com.example.backend.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private static final Logger logger = LoggerFactory.getLogger(UserController.class);
    
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * 获取用户列表
     */
    @GetMapping("/list")
    public ResponseResult<Map<String, Object>> getUserList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        
        logger.info("获取用户列表，页码：{}，每页大小：{}，关键词：{}", page, pageSize, keyword);
        
        // 创建分页对象
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "id"));
        
        Page<User> userPage;
        
        if (keyword != null && !keyword.isEmpty()) {
            // 根据关键词搜索用户
            userPage = userRepository.findByUsernameContaining(keyword, pageable);
        } else {
            // 获取所有用户
            userPage = userRepository.findAll(pageable);
        }
        
        // 构建响应
        Map<String, Object> response = new HashMap<>();
        response.put("list", userPage.getContent());
        response.put("total", userPage.getTotalElements());
        
        return ResponseResult.success(response);
    }

    /**
     * 获取用户详情
     */
    @GetMapping("/{id}")
    public ResponseResult<User> getUserById(@PathVariable Long id) {
        logger.info("获取用户详情，ID：{}", id);
        return userRepository.findById(id)
                .map(ResponseResult::success)
                .orElse(ResponseResult.error(404, "用户不存在"));
    }

    /**
     * 创建用户
     */
    @PostMapping("/create")
    public ResponseResult<User> createUser(@RequestBody User user) {
        logger.info("创建用户：{}", user.getUsername());
        
        // 检查用户名是否已存在
        if (userRepository.findByUsername(user.getUsername()).isPresent()) {
            return ResponseResult.error(HttpStatus.CONFLICT.value(), "用户名已存在");
        }
        
        // 加密密码
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        
        // 保存用户
        User savedUser = userRepository.save(user);
        
        return ResponseResult.success("用户创建成功", savedUser);
    }

    /**
     * 更新用户
     */
    @PutMapping("/{id}")
    public ResponseResult<User> updateUser(@PathVariable Long id, @RequestBody User userDetails) {
        logger.info("更新用户，ID：{}", id);
        
        return userRepository.findById(id)
                .map(user -> {
                    // 更新用户信息
                    user.setUsername(userDetails.getUsername());
                    if (userDetails.getPassword() != null && !userDetails.getPassword().isEmpty()) {
                        user.setPassword(passwordEncoder.encode(userDetails.getPassword()));
                    }
                    user.setEnabled(userDetails.isEnabled());
                    user.setRoles(userDetails.getRoles());
                    
                    // 保存更新
                    User updatedUser = userRepository.save(user);
                    return ResponseResult.success("用户更新成功", updatedUser);
                })
                .orElse(ResponseResult.error(404, "用户不存在"));
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    public ResponseResult<String> deleteUser(@PathVariable Long id) {
        logger.info("删除用户，ID：{}", id);
        
        return userRepository.findById(id)
                .map(user -> {
                    userRepository.delete(user);
                    return ResponseResult.success("用户删除成功", "");
                })
                .orElse(ResponseResult.error(404, "用户不存在"));
    }

    /**
     * 获取当前用户信息
     */
    @GetMapping("/info")
    public ResponseResult<Map<String, Object>> getUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserDetails)) {
            return ResponseResult.error(HttpStatus.UNAUTHORIZED.value(), "未授权访问");
        }
        
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String username = userDetails.getUsername();
        
        logger.info("获取当前用户信息，用户名：{}", username);
        
        return userRepository.findByUsername(username)
                .map(user -> {
                    Map<String, Object> userInfo = new HashMap<>();
                    userInfo.put("id", user.getId());
                    userInfo.put("username", user.getUsername());
                    userInfo.put("roles", user.getRoles().stream().map(role -> role.getName()).toList());
                    userInfo.put("enabled", user.isEnabled());
                    
                    return ResponseResult.success(userInfo);
                })
                .orElse(ResponseResult.error(404, "用户不存在"));
    }
}