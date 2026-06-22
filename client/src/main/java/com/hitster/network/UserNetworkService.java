package com.hitster.network;

import com.hitster.dto.user.UpdateProfileRequestDTO;

import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

/* Calls profile, leaderboard, and account endpoints. */
public class UserNetworkService {

    private final ApiClient apiClient;

    /* Creates the user service client. */
    public UserNetworkService() {
        this.apiClient = new ApiClient();
    }

    /* Gets leaderboard entries. */
    public CompletableFuture<HttpResponse<String>> getLeaderboard() {
        return apiClient.get("/users/leaderboard");
    }

    /* Gets the current user's profile. */
    public CompletableFuture<HttpResponse<String>> getUserProfile() {
        return apiClient.get("/users/me");
    }

    /* Deletes the current user's account. */
    public CompletableFuture<HttpResponse<String>> deleteAccount() {
        return apiClient.delete("/users/me");
    }

    /* Updates the current user's profile text fields. */
    public CompletableFuture<HttpResponse<String>> updateProfileDetails(String newUsername, String newEmail,
            String profilePictureDataUrl) {
        UpdateProfileRequestDTO requestDTO = new UpdateProfileRequestDTO(newUsername, newEmail, profilePictureDataUrl);
        return apiClient.put("/users/me", requestDTO);
    }

    /* Updates the current user's profile image. */
    public CompletableFuture<HttpResponse<String>> updateProfileImage(String username, String email,
            String profilePictureDataUrl) {
        UpdateProfileRequestDTO requestDTO = new UpdateProfileRequestDTO(username, email, profilePictureDataUrl);
        return apiClient.put("/users/me", requestDTO);
    }
}
