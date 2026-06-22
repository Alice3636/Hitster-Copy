package com.hitster.controller;

import com.hitster.dto.user.LeaderboardResponseDTO;
import com.hitster.dto.user.UpdateProfileRequestDTO;
import com.hitster.dto.user.UserProfileResponseDTO;
import com.hitster.service.DatabaseService;
import com.hitster.service.EmailValidationUtil;
import com.hitster.service.FileService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/me")
    public UserProfileResponseDTO getMe(HttpServletRequest request) {
        Long userId = getJwtUserId(request);

        UserProfileResponseDTO user = DatabaseService.getUserMeById(userId);
        if (user == null) {
            throw new NotFoundException("User not found: " + userId);
        }

        return user;
    }

    @GetMapping("/leaderboard")
    public LeaderboardResponseDTO getLeaderboard() {
        return DatabaseService.getLeaderboard();
    }

    @PutMapping("/me")
    public UserProfileResponseDTO updateMe(@RequestBody UpdateProfileRequestDTO request,
                              HttpServletRequest httpRequest) {
        Long userId = getJwtUserId(httpRequest);

        if (request == null ||
                isBlank(request.username()) ||
                isBlank(request.email())) {
            throw new IllegalArgumentException("Username and email are required.");
        }

        String username = request.username().trim();
        String email = request.email().trim();

        if (!EmailValidationUtil.isValidEmail(email)) {
            throw new InvalidEmailException("Invalid email format or domain.");
        }

        validateProfileImage(request.profilePictureDataUrl());

        if (DatabaseService.usernameExistsForOtherUser(userId, username)) {
            throw new DuplicateFieldException("TAKEN_USERNAME_ERR", "Username is already taken.");
        }

        if (DatabaseService.emailExistsForOtherUser(userId, email)) {
            throw new DuplicateFieldException("TAKEN_EMAIL_ERR", "Email is already taken.");
        }

        boolean updated = DatabaseService.updateCurrentUser(userId,
                new UpdateProfileRequestDTO(username, email, request.profilePictureDataUrl()));
        if (!updated) {
            throw new IllegalArgumentException("User update failed.");
        }

        if (!isBlank(request.profilePictureDataUrl())) {
            updateProfilePicture(userId, request.profilePictureDataUrl());
        }

        UserProfileResponseDTO user = DatabaseService.getUserMeById(userId);
        if (user == null) {
            throw new NotFoundException("User not found: " + userId);
        }

        return user;
    }

    @DeleteMapping("/me")
    public String deleteMe(HttpServletRequest request) {
        Long userId = getJwtUserId(request);

        boolean deleted = DatabaseService.deleteUserById(userId);
        if (!deleted) {
            throw new NotFoundException("User not found: " + userId);
        }

        return "OK";
    }

    private Long getJwtUserId(HttpServletRequest request) {
        Object jwtUserIdObj = request.getAttribute("jwtUserId");

        if (jwtUserIdObj == null) {
            throw new IllegalArgumentException("Missing authenticated user.");
        }

        if (jwtUserIdObj instanceof Integer) {
            return ((Integer) jwtUserIdObj).longValue();
        }

        if (jwtUserIdObj instanceof Long) {
            return (Long) jwtUserIdObj;
        }

        return Long.parseLong(String.valueOf(jwtUserIdObj));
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

    private void updateProfilePicture(Long userId, String profilePictureDataUrl) {
        try {
            String storedPicturePath = FileService.saveProfilePicture(profilePictureDataUrl, userId);
            if (!DatabaseService.updateUserProfilePicturePath(userId, storedPicturePath)) {
                throw new IllegalArgumentException("Profile picture update failed.");
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new InvalidImageFormatException(e.getMessage());
        }
    }
}
