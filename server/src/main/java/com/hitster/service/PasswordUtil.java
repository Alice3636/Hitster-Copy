package com.hitster.service;

import org.mindrot.jbcrypt.BCrypt;

public class PasswordUtil {

    /**
     * 
     * @param password The plain-text password chosen by the user
     * @return The securely hashed password string ready to be stored in the
     *         database
     */
    public static String hashPassword(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    /**
     * @param password   The raw password attempt provided during login
     * @param storedHash The BCrypt hash retrieved from the database
     * @return true if the password matches the hash, false otherwise
     */
    public static boolean verifyPassword(String password, String storedHash) {
        return BCrypt.checkpw(password, storedHash);
    }

}