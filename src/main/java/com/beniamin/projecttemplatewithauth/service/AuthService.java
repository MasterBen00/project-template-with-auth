package com.beniamin.projecttemplatewithauth.service;

import com.beniamin.projecttemplatewithauth.dto.LoginDto;
import com.beniamin.projecttemplatewithauth.dto.SignUpDto;

public interface AuthService {
    String login(LoginDto loginDto);
    String register(SignUpDto signUpDto);
}

