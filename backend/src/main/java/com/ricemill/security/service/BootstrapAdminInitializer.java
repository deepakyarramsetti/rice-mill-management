package com.ricemill.security.service;

import com.ricemill.security.entity.RoleEntity;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.entity.UserRoleEntity;
import com.ricemill.security.repository.RoleJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import com.ricemill.security.repository.UserRoleJpaRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("bootstrap-admin & !dev")
public class BootstrapAdminInitializer implements org.springframework.boot.CommandLineRunner {
    private final UserJpaRepository users;
    private final UserRoleJpaRepository userRoles;
    private final RoleJpaRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public BootstrapAdminInitializer(
        UserJpaRepository users,
        UserRoleJpaRepository userRoles,
        RoleJpaRepository roles,
        PasswordEncoder passwordEncoder,
        @Value("${ricemill.bootstrap-admin.username:}") String username,
        @Value("${ricemill.bootstrap-admin.password:}") String password
    ) {
        this.users = users;
        this.userRoles = userRoles;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Set BOOTSTRAP_ADMIN_USERNAME and BOOTSTRAP_ADMIN_PASSWORD for the one-time bootstrap-admin profile.");
        }
        if (password.length() < 12 || !password.matches("(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{12,}")) {
            throw new IllegalStateException("Bootstrap admin password must meet the 12-character complexity policy.");
        }
        if (users.existsByUsername(username)) return;
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setDisplayName("Mill Administrator");
        user.setMustChangePassword(true);
        users.save(user);
        RoleEntity adminRole = roles.findByCode("ADMIN")
            .orElseThrow(() -> new IllegalStateException("The ADMIN role is required for bootstrap."));
        userRoles.save(new UserRoleEntity(user.getId(), adminRole.getId()));
    }
}
