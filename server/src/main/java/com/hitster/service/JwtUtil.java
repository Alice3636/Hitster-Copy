package com.hitster.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Utility class for generating and validating JSON Web Tokens (JWT).
 * Used for stateless user authentication across the application.
 */
public class JwtUtil {

        private static final String SECRET = "hitster-super-secret-key-change-this-to-a-long-secret-1234567890";

        private static final SecretKey KEY = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));

        private static final long EXPIRATION_MS = 1000L * 60 * 60 * 24;

        /**
         * Creates a signed JWT containing the user's essential session data.
         * 
         * @param userId   The unique database ID of the user
         * @param username The user's display name
         * @param isAdmin  Indicates if the user has elevated privileges
         * @return A Base64-encoded JWT string ready to be sent to the client
         */
        public static String generateToken(Long userId, String username, boolean isAdmin) {
                Date now = new Date();
                Date expiry = new Date(now.getTime() + EXPIRATION_MS);

                return Jwts.builder()
                                .claim("userId", userId)
                                .claim("username", username)
                                .claim("isAdmin", isAdmin)
                                .setSubject(username)
                                .setIssuedAt(now)
                                .setExpiration(expiry)
                                .signWith(KEY)
                                .compact();
        }

        /**
         * Parses and validates an incoming JWT string.
         * If the token is expired or the signature has been tampered with,
         * this will throw a JwtException that should be caught by the authentication
         * filter.
         * 
         * @param token The raw JWT string provided by the client header
         * @return The extracted claims (payload) containing the user details
         */
        public static Claims parseToken(String token) {
                return Jwts.parserBuilder()
                                .setSigningKey(KEY)
                                .build()
                                .parseClaimsJws(token)
                                .getBody();
        }
}