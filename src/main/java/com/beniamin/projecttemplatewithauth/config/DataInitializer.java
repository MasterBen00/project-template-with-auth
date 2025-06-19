package com.beniamin.projecttemplatewithauth.config;

import com.beniamin.projecttemplatewithauth.entity.Role;
import com.beniamin.projecttemplatewithauth.entity.RoleName;
import com.beniamin.projecttemplatewithauth.entity.User;
import com.beniamin.projecttemplatewithauth.repository.RoleRepository;
import com.beniamin.projecttemplatewithauth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:admin}")
    private String adminUsername;

    @Value("${app.admin.email:admin@example.com}")
    private String adminEmail;

    @Value("${app.admin.password:adminpassword}")
    private String adminPassword;

    @Value("${app.superadmin.username:superadmin}")
    private String superAdminUsername;

    @Value("${app.superadmin.email:superadmin@example.com}")
    private String superAdminEmail;

    @Value("${app.superadmin.password:superadminpassword}")
    private String superAdminPassword;

    public DataInitializer(RoleRepository roleRepository, UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        Arrays.stream(RoleName.values()).forEach(roleName -> {
            if (roleRepository.findByName(roleName).isEmpty()) {
                Role role = new Role(roleName);
                roleRepository.save(role);
                System.out.println("Initialized role: " + roleName);
            }
        });

        if (userRepository.findByUsername(adminUsername).isEmpty() && userRepository.findByEmail(adminEmail).isEmpty()) {
            User adminUser = new User();
            adminUser.setUsername(adminUsername);
            adminUser.setEmail(adminEmail);
            adminUser.setPassword(passwordEncoder.encode(adminPassword));

            Role adminRole = roleRepository.findByName(RoleName.ROLE_ADMIN)
                    .orElseThrow(() -> new RuntimeException("Error: ROLE_ADMIN is not found."));
            Set<Role> roles = new HashSet<>();
            roles.add(adminRole);
            adminUser.setRoles(roles);

            userRepository.save(adminUser);
            System.out.println("Initialized admin user: " + adminUsername);
        } else {
            System.out.println("Admin user (" + adminUsername + " / " + adminEmail + ") already exists.");
        }

        // Initialize superadmin user
        if (userRepository.findByUsername(superAdminUsername).isEmpty() && userRepository.findByEmail(superAdminEmail).isEmpty()) {
            User superAdminUser = new User();
            superAdminUser.setUsername(superAdminUsername);
            superAdminUser.setEmail(superAdminEmail);
            superAdminUser.setPassword(passwordEncoder.encode(superAdminPassword));

            Role superAdminRole = roleRepository.findByName(RoleName.ROLE_SUPER_ADMIN)
                    .orElseThrow(() -> new RuntimeException("Error: ROLE_SUPER_ADMIN is not found."));
            Set<Role> roles = new HashSet<>();
            roles.add(superAdminRole);
            superAdminUser.setRoles(roles);

            userRepository.save(superAdminUser);
            System.out.println("Initialized super admin user: " + superAdminUsername);
        } else {
            System.out.println("Super admin user (" + superAdminUsername + " / " + superAdminEmail + ") already exists.");
        }
    }
}
