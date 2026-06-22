package com.hitster.model;

public class Player {
    private final String id;
    private String username;
    private int score;
    private int tokens;

    public Player(String id, String username) {
        this.id = id;
        this.username = username;
        this.score = 0;
        this.tokens = 0;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public int getScore() {
        return score;
    }

    public void addPoint() {
        this.score++;
    }

    public int getTokens() {
        return tokens;
    }

    public void addToken() {
        this.tokens++;
    }

    public boolean useToken() {
        if (tokens <= 0) {
            return false;
        }
        tokens--;
        return true;
    }

    @Override
    public String toString() {
        return "Player{" +
                "id='" + id + '\'' +
                ", username='" + username + '\'' +
                ", score=" + score +
                ", tokens=" + tokens +
                '}';
    }
}