package com.hitster.controller;

import com.hitster.dto.auth.ForgotPasswordRequestDTO;
import com.hitster.dto.auth.LoginRequestDTO;
import com.hitster.dto.auth.LoginResponseDTO;
import com.hitster.dto.auth.RegisterRequestDTO;
import com.hitster.dto.auth.ResetPasswordRequestDTO;
import com.hitster.service.AuthService;
import com.hitster.service.DatabaseService;
import com.hitster.service.EmailValidationUtil;
import com.hitster.service.FileService;
import com.hitster.service.JwtUtil;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @PostMapping("/register")
    public LoginResponseDTO register(@RequestBody RegisterRequestDTO request) {
        if (request == null ||
                isBlank(request.username()) ||
                isBlank(request.email()) ||
                isBlank(request.password())) {
            throw new IllegalArgumentException("Username, email, and password are required.");
        }

        String username = request.username().trim();
        String email = request.email().trim();
        String password = request.password();
        String pictureDataUrl = request.pictureDataUrl();

        if (!EmailValidationUtil.isValidEmail(email)) {
            throw new InvalidEmailException("Invalid email format or domain.");
        }

        if (DatabaseService.usernameExists(username)) {
            throw new DuplicateFieldException("TAKEN_USERNAME_ERR", "Username is already taken.");
        }

        if (DatabaseService.emailExists(email)) {
            throw new DuplicateFieldException("TAKEN_EMAIL_ERR", "Email is already taken.");
        }

        validateProfileImage(pictureDataUrl);

        int newUserId = AuthService.register(
                username,
                email,
                password,
                pictureDataUrl);

        if (newUserId <= 0) {
            throw new IllegalArgumentException("Registration failed.");
        }

        String token = JwtUtil.generateToken((long) newUserId, username, false);

        return new LoginResponseDTO((long) newUserId, username, false, token);
    }

    @PostMapping("/login")
    public LoginResponseDTO login(@RequestBody LoginRequestDTO request) {
        if (request == null || isBlank(request.email()) || isBlank(request.password())) {
            throw new IllegalArgumentException("Email and password are required.");
        }

        String email = request.email().trim();
        String password = request.password();

        boolean ok = AuthService.login(email, password);

        if (!ok) {
            throw new CredentialsInvalidException("Invalid email or password.");
        }

        Long userId = AuthService.getUserIdByEmail(email);
        String username = AuthService.getUsernameByEmail(email);
        boolean isAdmin = AuthService.isAdminByEmail(email);

        String token = JwtUtil.generateToken(userId, username, isAdmin);

        return new LoginResponseDTO(userId, username, isAdmin, token);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@RequestBody ForgotPasswordRequestDTO request) {
        if (request == null || isBlank(request.email())) {
            throw new IllegalArgumentException("Email is required.");
        }

        String email = request.email().trim();

        if (!EmailValidationUtil.isValidEmail(email)) {
            throw new InvalidEmailException("Invalid email format or domain.");
        }

        AuthService.processForgotPassword(email);
        return ResponseEntity.ok("A verification code has been sent to your email.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@RequestBody ResetPasswordRequestDTO request) {
        if (request == null ||
                isBlank(request.email()) ||
                isBlank(request.code()) ||
                isBlank(request.newPassword())) {
            throw new IllegalArgumentException("All fields are required.");
        }

        boolean isSuccess = AuthService.verifyCodeAndResetPassword(request.email().trim(), request.code().trim(),
                request.newPassword());

        if (isSuccess) {
            return ResponseEntity.ok("Password has been reset successfully.");
        }

        throw new IllegalArgumentException("Invalid or expired verification code.");
    }

    @PostMapping("/logout")
    public String logout() {
        return "OK";
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void validateProfileImage(String profilePictureDataUrl) {
        try {
            FileService.validateProfilePictureDataUrl(profilePictureDataUrl);
        } catch (IllegalArgumentException e) {
            throw new InvalidImageFormatException(e.getMessage());
        }
    }
}
