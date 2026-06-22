package com.hitster.session;

/* Keeps the logged-in user's client session data. */
public class UserSession {

    private static UserSession instance;

    private Long userId;
    private String userName;
    private String token;
    private boolean isAdmin;

    /* Keeps session creation inside the singleton. */
    private UserSession() {
    }

    /* Returns the shared user session. */
    public static UserSession getInstance() {
        if (instance == null) {
            instance = new UserSession();
        }
        return instance;
    }

    /* Returns the current user id. */
    public Long getUserId() {
        return userId;
    }

    /* Updates the current user id. */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /* Returns the current username. */
    public String getUserName() {
        return userName;
    }

    /* Updates the current username. */
    public void setUserName(String userName) {
        this.userName = userName;
    }

    /* Returns the current auth token. */
    public String getToken() {
        return token;
    }

    /* Updates the current auth token. */
    public void setToken(String token) {
        this.token = token;
    }

    /* Returns whether the user is an admin. */
    public boolean getIsAdmin() {
        return isAdmin;
    }

    /* Updates whether the user is an admin. */
    public void setIsAdmin(boolean isAdmin) {
        this.isAdmin = isAdmin;
    }

    /* Clears the stored user session. */
    public void cleanUserSession() {
        this.userId = null;
        this.userName = null;
        this.token = null;
        this.isAdmin = false;

    }
}
