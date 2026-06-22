package com.hitster.service;

import com.hitster.controller.NotFoundException;

import java.io.IOException;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages all authentication, registration, and account recovery flows.
 * This service acts as the middleman between the REST controllers and the
 * various underlying utilities (database, file storage, email, and password
 * hashing).
 */
public class AuthService {

    private final static Map<String, String> otpStorage = new ConcurrentHashMap<>();

    /**
     * Registers a new user account.
     * Handles hashing the raw password and manages saving an uploaded
     * profile picture to the local file system before persisting the final record
     * to the database.
     * 
     * @return The newly generated user ID, or -1 if the registration failed
     */
    public static int register(String username, String email, String password, String pictureDataUrl) {
        String hash = PasswordUtil.hashPassword(password);
        int newUserId = DatabaseService.registerUser(username, email, hash, null);

        if (newUserId <= 0) {
            return -1;
        }

        if (pictureDataUrl != null && !pictureDataUrl.isBlank()) {
            try {
                String generatedPicturePath = FileService.saveProfilePicture(pictureDataUrl, newUserId);
                if (!DatabaseService.updateUserProfilePicturePath((long) newUserId, generatedPicturePath)) {
                    DatabaseService.deleteUserById((long) newUserId);
                    return -1;
                }
            } catch (IOException | IllegalArgumentException e) {
                e.printStackTrace();
                DatabaseService.deleteUserById((long) newUserId);
                return -1;
            }
        }

        return newUserId;
    }

    /**
     * Authenticates a user by comparing the provided raw password against
     * the securely stored BCrypt hash in the database.
     */
    public static boolean login(String email, String password) {
        String storedHash = DatabaseService.getUserPasswordHash(email);

        if (storedHash == null) {
            return false;
        }

        return PasswordUtil.verifyPassword(password, storedHash);
    }

    public static Long getUserIdByEmail(String email) {
        return DatabaseService.getUserIdByEmail(email);
    }

    public static String getUsernameByEmail(String email) {
        return DatabaseService.getUsernameByEmail(email);
    }

    public static boolean isAdminByEmail(String email) {
        return DatabaseService.isAdminByEmail(email);
    }

    /**
     * Initiates the password recovery flow.
     * Generates a random 6-digit OTP, dispatches it via email, and temporarily
     * stores it.
     * 
     * @throws NotFoundException If the email is not registered in the system
     */
    public static void processForgotPassword(String email) {
        boolean userExists = DatabaseService.emailExists(email);

        if (!userExists) {
            throw new NotFoundException("No account was found for this email.");
        }

        String otpCode = String.format("%06d", new Random().nextInt(1000000));

        String subject = "Hitster - Your Password Reset Code";
        String text = "Hello,\n\nYou have requested to reset your password.\n" +
                "Your verification code is: " + otpCode + "\n\n" +
                "Please enter this code in the Hitster app to set a new password.";

        EmailSenderService.sendEmail(email, subject, text);
        otpStorage.put(email, otpCode);
    }

    
    public static boolean verifyCodeAndResetPassword(String email, String code, String newPassword) {
        String validCode = otpStorage.get(email);

        if (validCode != null && validCode.equals(code)) {

            String hashedPassword = PasswordUtil.hashPassword(newPassword);

            DatabaseService.updateUserPassword(email, hashedPassword);

            otpStorage.remove(email);
            return true;
        }

        return false;
    }
}
