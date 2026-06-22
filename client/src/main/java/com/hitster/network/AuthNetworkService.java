package com.hitster.network;

import com.hitster.dto.auth.ForgotPasswordRequestDTO;
import com.hitster.dto.auth.LoginRequestDTO;
import com.hitster.dto.auth.RegisterRequestDTO;
import com.hitster.dto.auth.ResetPasswordRequestDTO;

import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

/* Calls login, registration, and password reset endpoints. */
public class AuthNetworkService {

    private final ApiClient apiClient;

    /* Creates the auth service client. */
    public AuthNetworkService() {
        this.apiClient = new ApiClient();
    }

    /* Registers a new user account. */
    public CompletableFuture<HttpResponse<String>> register(String username, String email, String password,
            String pictureDataUrl) {
        RegisterRequestDTO requestDTO = new RegisterRequestDTO(username, email, password, pictureDataUrl);
        return apiClient.post("/auth/register", requestDTO);
    }

    /* Starts password recovery for an email. */
    public CompletableFuture<HttpResponse<String>> forgotPassword(String email) {
        ForgotPasswordRequestDTO requestDTO = new ForgotPasswordRequestDTO(email);
        return apiClient.post("/auth/forgot-password", requestDTO);
    }

    /* Logs in and asks for a session token. */
    public CompletableFuture<HttpResponse<String>> login(String email, String password) {
        LoginRequestDTO requestDTO = new LoginRequestDTO(email, password);
        return apiClient.post("/auth/login", requestDTO);
    }

    /* Finishes password reset with the emailed code. */
    public CompletableFuture<HttpResponse<String>> resetPassword(String email, String code, String newPassword) {
        ResetPasswordRequestDTO requestDTO = new ResetPasswordRequestDTO(email, code, newPassword);

        return apiClient.post("/auth/reset-password", requestDTO);
    }
}
