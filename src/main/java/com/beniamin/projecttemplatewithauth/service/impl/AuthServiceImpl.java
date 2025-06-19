package com.beniamin.projecttemplatewithauth.service.impl;

import com.beniamin.projecttemplatewithauth.dto.LoginDto;
import com.beniamin.projecttemplatewithauth.dto.SignUpDto;
import com.beniamin.projecttemplatewithauth.entity.Role;
import com.beniamin.projecttemplatewithauth.entity.RoleName;
import com.beniamin.projecttemplatewithauth.entity.User;
import com.beniamin.projecttemplatewithauth.exception.ApiException;
import com.beniamin.projecttemplatewithauth.repository.RoleRepository;
import com.beniamin.projecttemplatewithauth.repository.UserRepository;
import com.beniamin.projecttemplatewithauth.security.JwtTokenProvider;
import com.beniamin.projecttemplatewithauth.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;


    public AuthServiceImpl(AuthenticationManager authenticationManager,
                           UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider jwtTokenProvider) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public String login(LoginDto loginDto) {
        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                loginDto.getUsernameOrEmail(), loginDto.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        return jwtTokenProvider.generateToken(authentication.getName());
    }

    @Override
    public String register(SignUpDto signUpDto) {
        // Check if username exists in database
        if(userRepository.existsByUsername(signUpDto.getUsername())){
            throw new ApiException(HttpStatus.BAD_REQUEST, "Username already exists!");
        }

        // Check if email exists in database
        if(userRepository.existsByEmail(signUpDto.getEmail())){
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email already exists!");
        }

        User user = new User();
        user.setUsername(signUpDto.getUsername());
        user.setEmail(signUpDto.getEmail());
        user.setPassword(passwordEncoder.encode(signUpDto.getPassword()));

        Set<Role> roles = new HashSet<>();
        Role userRole = roleRepository.findByName(RoleName.ROLE_USER).orElseGet(() -> {
            Role newRole = new Role(RoleName.ROLE_USER);
            return roleRepository.save(newRole);
        });
        roles.add(userRole);
        user.setRoles(roles);

        userRepository.save(user);

        return "User registered successfully!";
    }
}

