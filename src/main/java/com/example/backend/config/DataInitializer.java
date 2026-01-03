package com.example.backend.config;

import com.example.backend.entity.Permission;
import com.example.backend.entity.Role;
import com.example.backend.entity.User;
import com.example.backend.repository.PermissionRepository;
import com.example.backend.repository.RoleRepository;
import com.example.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
@Order(2) // 确保在Liquibase执行后运行
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        // 检查并创建权限（如果不存在）
        if (permissionRepository.findByName("USER_READ").isEmpty()) {
            Permission userReadPermission = new Permission();
            userReadPermission.setName("USER_READ");
            userReadPermission.setDescription("Permission to read user information");
            permissionRepository.save(userReadPermission);
        }

        if (permissionRepository.findByName("USER_WRITE").isEmpty()) {
            Permission userWritePermission = new Permission();
            userWritePermission.setName("USER_WRITE");
            userWritePermission.setDescription("Permission to modify user information");
            permissionRepository.save(userWritePermission);
        }

        if (permissionRepository.findByName("ADMIN_PANEL").isEmpty()) {
            Permission adminPanelPermission = new Permission();
            adminPanelPermission.setName("ADMIN_PANEL");
            adminPanelPermission.setDescription("Permission to access admin panel");
            permissionRepository.save(adminPanelPermission);
        }

        // 检查并创建角色（如果不存在）
        if (roleRepository.findByName("ADMIN").isEmpty()) {
            Role adminRole = new Role();
            adminRole.setName("ADMIN");
            adminRole.setDescription("Administrator role with full access");
            roleRepository.save(adminRole); // 先保存角色以获取ID
            
            // 然后更新权限关联
            Permission userReadPerm = permissionRepository.findByName("USER_READ").orElse(null);
            Permission userWritePerm = permissionRepository.findByName("USER_WRITE").orElse(null);
            Permission adminPanelPerm = permissionRepository.findByName("ADMIN_PANEL").orElse(null);
            
            if (userReadPerm != null && userWritePerm != null && adminPanelPerm != null) {
                adminRole.setPermissions(Set.of(userReadPerm, userWritePerm, adminPanelPerm));
                roleRepository.save(adminRole); // 保存关联
            }
        }

        if (roleRepository.findByName("USER").isEmpty()) {
            Role userRole = new Role();
            userRole.setName("USER");
            userRole.setDescription("Regular user role");
            roleRepository.save(userRole); // 先保存角色以获取ID
            
            // 然后更新权限关联
            Permission userReadPerm = permissionRepository.findByName("USER_READ").orElse(null);
            if (userReadPerm != null) {
                userRole.setPermissions(Set.of(userReadPerm));
                roleRepository.save(userRole); // 保存关联
            }
        }

        // 检查并创建/更新默认用户
        userRepository.findByUsername("admin").ifPresentOrElse(
            user -> {
                // 如果用户存在但密码不正确，更新密码
                if (!passwordEncoder.matches("123456", user.getPassword())) {
                    user.setPassword(passwordEncoder.encode("123456"));
                    user.setEnabled(true);
                    userRepository.save(user);
                    System.out.println("Updated admin user password");
                }
            },
            () -> {
                // 如果用户不存在，创建新用户
                Role adminRole = roleRepository.findByName("ADMIN").orElse(null);
                if (adminRole != null) {
                    User admin = new User();
                    admin.setUsername("admin");
                    admin.setPassword(passwordEncoder.encode("123456"));
                    admin.setEnabled(true);
                    admin.setRoles(Set.of(adminRole));
                    userRepository.save(admin);
                }
            }
        );

        userRepository.findByUsername("user").ifPresentOrElse(
            user -> {
                // 如果用户存在但密码不正确，更新密码
                if (!passwordEncoder.matches("123456", user.getPassword())) {
                    user.setPassword(passwordEncoder.encode("123456"));
                    user.setEnabled(true);
                    userRepository.save(user);
                    System.out.println("Updated user password");
                }
            },
            () -> {
                Role userRole = roleRepository.findByName("USER").orElse(null);
                if (userRole != null) {
                    User user = new User();
                    user.setUsername("user");
                    user.setPassword(passwordEncoder.encode("123456"));
                    user.setEnabled(true);
                    user.setRoles(Set.of(userRole));
                    userRepository.save(user);
                }
            }
        );
    }
}