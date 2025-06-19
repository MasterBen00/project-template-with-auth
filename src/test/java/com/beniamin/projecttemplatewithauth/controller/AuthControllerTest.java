package com.beniamin.projecttemplatewithauth.controller;

import com.beniamin.projecttemplatewithauth.dto.JwtAuthResponseDto;
import com.beniamin.projecttemplatewithauth.dto.LoginDto;
import com.beniamin.projecttemplatewithauth.dto.SignUpDto;
import com.beniamin.projecttemplatewithauth.dto.TokenRefreshRequestDto;
import com.beniamin.projecttemplatewithauth.entity.Role;
import com.beniamin.projecttemplatewithauth.entity.RoleName;
import com.beniamin.projecttemplatewithauth.entity.User;
import com.beniamin.projecttemplatewithauth.repository.RoleRepository;
import com.beniamin.projecttemplatewithauth.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.result.MockMvcResultHandlers;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.TestcontainersConfiguration;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@Testcontainers
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    private static final String EMAIL = "test@example.com";
    private static final String USERNAME = "testuser";
    private static final String PASSWORD = "password123";

    @BeforeEach
    public void setup() {
        // Clean up database for each test
        userRepository.deleteAll();

        // Note: Don't delete roles - just recreate them if they don't exist
        ensureRolesExist();
    }

    private void ensureRolesExist() {
        if (roleRepository.findByName(RoleName.ROLE_USER).isEmpty()) {
            Role userRole = new Role();
            userRole.setName(RoleName.ROLE_USER);
            roleRepository.save(userRole);
        }

        if (roleRepository.findByName(RoleName.ROLE_ADMIN).isEmpty()) {
            Role adminRole = new Role();
            adminRole.setName(RoleName.ROLE_ADMIN);
            roleRepository.save(adminRole);
        }
    }

    @Test
    public void testSignUp() throws Exception {
        // Arrange
        SignUpDto signUpDto = new SignUpDto();
        signUpDto.setUsername(USERNAME);
        signUpDto.setEmail(EMAIL);
        signUpDto.setPassword(PASSWORD);

        // Act & Assert
        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(signUpDto)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isCreated())
                .andExpect(result -> {
                    String responseString = result.getResponse().getContentAsString();
                    assertNotNull(responseString);
                });

        // Verify user was created
        User user = userRepository.findByUsername(USERNAME).orElse(null);
        assertNotNull(user);
    }

    @Test
    @Transactional
    public void testLogin() throws Exception {
        // Create a user with a role using a native SQL approach to avoid JPA cascade issues
        User user = new User();
        user.setUsername(USERNAME);
        user.setEmail(EMAIL);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        User savedUser = userRepository.save(user);

        // Get the user role
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER).orElseThrow();

        // Manually insert the user-role association
        entityManager.createNativeQuery(
                "INSERT INTO users_roles (user_id, role_id) VALUES (?, ?)")
                .setParameter(1, savedUser.getId())
                .setParameter(2, userRole.getId())
                .executeUpdate();

        // Flush to make sure the changes are visible
        entityManager.flush();

        // Login should succeed
        LoginDto loginDto = new LoginDto();
        loginDto.setUsernameOrEmail(USERNAME);
        loginDto.setPassword(PASSWORD);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDto)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()))
                .andExpect(jsonPath("$.tokenType", is("Bearer")));
    }

    @Test
    @Transactional
    public void testRefreshToken() throws Exception {
        // Create a user with a role using a native SQL approach
        User user = new User();
        user.setUsername(USERNAME);
        user.setEmail(EMAIL);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        User savedUser = userRepository.save(user);

        // Get the user role
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER).orElseThrow();

        // Manually insert the user-role association
        entityManager.createNativeQuery(
                "INSERT INTO users_roles (user_id, role_id) VALUES (?, ?)")
                .setParameter(1, savedUser.getId())
                .setParameter(2, userRole.getId())
                .executeUpdate();

        // Flush to make sure the changes are visible
        entityManager.flush();

        LoginDto loginDto = new LoginDto();
        loginDto.setUsernameOrEmail(USERNAME);
        loginDto.setPassword(PASSWORD);

        // Login to get refresh token
        ResultActions loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isOk());

        MvcResult mvcResult = loginResult.andReturn();
        String contentAsString = mvcResult.getResponse().getContentAsString();
        JwtAuthResponseDto loginResponse = objectMapper.readValue(contentAsString, JwtAuthResponseDto.class);

        // Now test refresh token endpoint
        TokenRefreshRequestDto refreshRequest = new TokenRefreshRequestDto();
        refreshRequest.setRefreshToken(loginResponse.getRefreshToken());

        mockMvc.perform(post("/api/auth/refreshtoken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(refreshRequest)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", is(loginResponse.getRefreshToken())))
                .andExpect(jsonPath("$.tokenType", is("Bearer")));
    }

    @Test
    @Transactional
    public void testLogout() throws Exception {
        // Create a user with a role using a native SQL approach
        User user = new User();
        user.setUsername(USERNAME);
        user.setEmail(EMAIL);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        User savedUser = userRepository.save(user);

        // Get the user role
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER).orElseThrow();

        // Manually insert the user-role association
        entityManager.createNativeQuery(
                "INSERT INTO users_roles (user_id, role_id) VALUES (?, ?)")
                .setParameter(1, savedUser.getId())
                .setParameter(2, userRole.getId())
                .executeUpdate();

        // Flush to make sure the changes are visible
        entityManager.flush();

        LoginDto loginDto = new LoginDto();
        loginDto.setUsernameOrEmail(USERNAME);
        loginDto.setPassword(PASSWORD);

        // Login to get refresh token
        ResultActions loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDto)))
                .andExpect(status().isOk());

        MvcResult mvcResult = loginResult.andReturn();
        String contentAsString = mvcResult.getResponse().getContentAsString();
        JwtAuthResponseDto loginResponse = objectMapper.readValue(contentAsString, JwtAuthResponseDto.class);

        // Now test logout endpoint
        TokenRefreshRequestDto logoutRequest = new TokenRefreshRequestDto();
        logoutRequest.setRefreshToken(loginResponse.getRefreshToken());

        mockMvc.perform(post("/api/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(logoutRequest)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isOk());

        // Try to use the refresh token after logout - should fail
        mockMvc.perform(post("/api/auth/refreshtoken")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(logoutRequest)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isForbidden());
    }

    @Test
    public void testInvalidLogin() throws Exception {
        // Arrange
        LoginDto loginDto = new LoginDto();
        loginDto.setUsernameOrEmail("nonexistent");
        loginDto.setPassword("wrongpassword");

        // Act & Assert
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginDto)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    public void testSignUpWithExistingUsername() throws Exception {
        // First create a user with the username
        User user = new User();
        user.setUsername(USERNAME);
        user.setEmail(EMAIL);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        User savedUser = userRepository.save(user);

        // Get the user role and associate it
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER).orElseThrow();
        entityManager.createNativeQuery(
                "INSERT INTO users_roles (user_id, role_id) VALUES (?, ?)")
                .setParameter(1, savedUser.getId())
                .setParameter(2, userRole.getId())
                .executeUpdate();

        // Flush to make sure the changes are visible
        entityManager.flush();

        // Try to register with same username but different email
        SignUpDto signUpDto = new SignUpDto();
        signUpDto.setUsername(USERNAME);
        signUpDto.setEmail("different@example.com");
        signUpDto.setPassword(PASSWORD);

        // Act & Assert
        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(signUpDto)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    public void testSignUpWithExistingEmail() throws Exception {
        // First create a user with the email
        User user = new User();
        user.setUsername(USERNAME);
        user.setEmail(EMAIL);
        user.setPassword(passwordEncoder.encode(PASSWORD));
        User savedUser = userRepository.save(user);

        // Get the user role and associate it
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER).orElseThrow();
        entityManager.createNativeQuery(
                "INSERT INTO users_roles (user_id, role_id) VALUES (?, ?)")
                .setParameter(1, savedUser.getId())
                .setParameter(2, userRole.getId())
                .executeUpdate();

        // Flush to make sure the changes are visible
        entityManager.flush();

        // Try to register with same email but different username
        SignUpDto signUpDto = new SignUpDto();
        signUpDto.setUsername("differentuser");
        signUpDto.setEmail(EMAIL);
        signUpDto.setPassword(PASSWORD);

        // Act & Assert
        mockMvc.perform(post("/api/auth/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(signUpDto)))
                .andDo(MockMvcResultHandlers.print())
                .andExpect(status().isBadRequest());
    }
}
