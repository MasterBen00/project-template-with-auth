package com.beniamin.projecttemplatewithauth.security;

import com.beniamin.projecttemplatewithauth.entity.Role;
import com.beniamin.projecttemplatewithauth.entity.RoleName;
import com.beniamin.projecttemplatewithauth.entity.User;
import com.beniamin.projecttemplatewithauth.repository.RoleRepository;
import com.beniamin.projecttemplatewithauth.repository.UserRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    @Autowired
    private JwtTokenProvider tokenProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {

        OAuth2AuthenticationToken oauthToken = (OAuth2AuthenticationToken) authentication;
        OAuth2User oAuth2User = oauthToken.getPrincipal();
        String provider = oauthToken.getAuthorizedClientRegistrationId();

        // Extract user info from OAuth2 data
        String email = extractEmail(oAuth2User, provider);
        String name = extractName(oAuth2User, provider);

        // Check if user exists, if not create a new one
        User user = processUserRegistration(provider, name, email);

        // Generate JWT token
        String token = tokenProvider.generateToken(user.getUsername());

        // Redirect to frontend with token
        String redirectUrl = UriComponentsBuilder.fromUriString("/")
                .queryParam("token", token)
                .build().toUriString();

        getRedirectStrategy().sendRedirect(request, response, redirectUrl);
    }

    private User processUserRegistration(String provider, String username, String email) {
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty()) {
            // Create a new user
            User user = new User();
            user.setUsername(generateUsername(username, provider));
            user.setEmail(email);
            // Generate a secure random password as OAuth2 users don't need a password
            user.setPassword(passwordEncoder.encode(generateRandomPassword()));

            // Assign USER role
            Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Error: USER Role not found"));
            Set<Role> roles = new HashSet<>();
            roles.add(userRole);
            user.setRoles(roles);

            return userRepository.save(user);
        }

        return userOptional.get();
    }

    private String extractEmail(OAuth2User oAuth2User, String provider) {
        Map<String, Object> attributes = oAuth2User.getAttributes();

        if ("google".equals(provider)) {
            return (String) attributes.get("email");
        } else if ("github".equals(provider)) {
            return (String) attributes.get("email");
        }

        return (String) attributes.get("email");
    }

    private String extractName(OAuth2User oAuth2User, String provider) {
        Map<String, Object> attributes = oAuth2User.getAttributes();

        if ("google".equals(provider)) {
            return (String) attributes.get("name");
        } else if ("github".equals(provider)) {
            return (String) attributes.get("login"); // GitHub uses 'login' for username
        }

        return (String) attributes.get("name");
    }

    private String generateUsername(String name, String provider) {
        // Remove spaces and add provider as suffix
        String baseUsername = name.replaceAll("\\s+", "") + "_" + provider;

        // Check if username exists and generate a unique one if needed
        String username = baseUsername;
        int i = 1;
        while (userRepository.existsByUsername(username)) {
            username = baseUsername + i;
            i++;
        }

        return username;
    }

    private String generateRandomPassword() {
        // Generate a secure random password
        return java.util.UUID.randomUUID().toString();
    }
}
