package com.beniamin.projecttemplatewithauth.controller;

import com.beniamin.projecttemplatewithauth.dto.JwtAuthResponseDto;
import com.beniamin.projecttemplatewithauth.dto.LoginDto;
import com.beniamin.projecttemplatewithauth.dto.SignUpDto;
import com.beniamin.projecttemplatewithauth.dto.TokenRefreshRequestDto;
import com.beniamin.projecttemplatewithauth.entity.RefreshToken;
import com.beniamin.projecttemplatewithauth.exception.TokenRefreshException;
import com.beniamin.projecttemplatewithauth.security.JwtTokenProvider;
import com.beniamin.projecttemplatewithauth.service.AuthService;
import com.beniamin.projecttemplatewithauth.service.RefreshTokenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final JwtTokenProvider tokenProvider;

    public AuthController(AuthService authService,
                          RefreshTokenService refreshTokenService,
                          JwtTokenProvider tokenProvider) {
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
        this.tokenProvider = tokenProvider;
    }

    // Build Login REST API
    @PostMapping(value = {"/login", "/signin"})
    public ResponseEntity<JwtAuthResponseDto> login(@Valid @RequestBody LoginDto loginDto){
        String token = authService.login(loginDto);

        // Create a refresh token
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(loginDto.getUsernameOrEmail());

        JwtAuthResponseDto jwtAuthResponse = new JwtAuthResponseDto(token, refreshToken.getToken());
        return ResponseEntity.ok(jwtAuthResponse);
    }

    // Build Register REST API
    @PostMapping(value = {"/register", "/signup"})
    public ResponseEntity<String> register(@Valid @RequestBody SignUpDto signUpDto){
        String response = authService.register(signUpDto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // Refresh token endpoint
    @PostMapping("/refreshtoken")
    public ResponseEntity<JwtAuthResponseDto> refreshToken(@Valid @RequestBody TokenRefreshRequestDto request) {
        String requestRefreshToken = request.getRefreshToken();

        return refreshTokenService.findByToken(requestRefreshToken)
                .map(refreshTokenService::verifyExpiration)
                .map(RefreshToken::getUser)
                .map(user -> {
                    String token = tokenProvider.generateToken(user.getUsername());
                    return ResponseEntity.ok(new JwtAuthResponseDto(token, requestRefreshToken));
                })
                .orElseThrow(() -> new TokenRefreshException(requestRefreshToken,
                        "Refresh token is not in database!"));
    }

    // Logout endpoint
    @PostMapping("/logout")
    public ResponseEntity<String> logoutUser(@Valid @RequestBody TokenRefreshRequestDto request) {
        String refreshToken = request.getRefreshToken();

        return refreshTokenService.findByToken(refreshToken)
                .map(token -> {
                    refreshTokenService.deleteByUserId(token.getUser().getUsername());
                    return ResponseEntity.ok("Logout successful");
                })
                .orElseThrow(() -> new TokenRefreshException(refreshToken,
                        "Refresh token is not valid!"));
    }
}
