package com.beniamin.projecttemplatewithauth.controller;

import com.beniamin.projecttemplatewithauth.dto.UserInfoDto;
import com.beniamin.projecttemplatewithauth.entity.User;
import com.beniamin.projecttemplatewithauth.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/test")
public class TestController {

    private final UserRepository userRepository;

    public TestController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    private UserInfoDto convertToUserInfoDto(User user) {
        if (user == null) {
            return null;
        }
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .collect(Collectors.toSet());
        return new UserInfoDto(user.getId(), user.getUsername(), user.getEmail(), roles);
    }

    // Endpoint accessible only by users with ROLE_USER
    @GetMapping("/user")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<UserInfoDto> getUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentPrincipalName = authentication.getName();
        User user = userRepository.findByUsernameOrEmail(currentPrincipalName, currentPrincipalName)
                .orElse(null); // Or throw an exception if user not found, though this shouldn't happen for an authenticated user
        return ResponseEntity.ok(convertToUserInfoDto(user));
    }

    // Endpoint accessible only by users with ROLE_ADMIN
    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserInfoDto>> getAllUsersInfo() {
        List<User> users = userRepository.findAll();
        List<UserInfoDto> userInfoDtos = users.stream()
                .map(this::convertToUserInfoDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(userInfoDtos);
    }

    // Endpoint accessible by users with ROLE_USER or ROLE_ADMIN
    @GetMapping("/all-roles")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<UserInfoDto> getInfoForAllAuthenticated() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentPrincipalName = authentication.getName();
        User user = userRepository.findByUsernameOrEmail(currentPrincipalName, currentPrincipalName)
                .orElse(null);
        return ResponseEntity.ok(convertToUserInfoDto(user));
    }

    // Endpoint accessible by any authenticated user to get their own info
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<UserInfoDto> getCurrentLoggedInUserInfo() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentPrincipalName = authentication.getName();
        User user = userRepository.findByUsernameOrEmail(currentPrincipalName, currentPrincipalName)
                .orElse(null); // Consider throwing ResourceNotFoundException if user is somehow not found
        return ResponseEntity.ok(convertToUserInfoDto(user));
    }

    // Example of how to get current user's roles directly from Authentication object
    @GetMapping("/my-roles")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Set<String>> getCurrentUserRoles(Authentication authentication) {
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        return ResponseEntity.ok(roles);
    }
}

