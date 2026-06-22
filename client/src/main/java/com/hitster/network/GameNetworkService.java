package com.hitster.network;

import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

/* Calls lobby matchmaking endpoints. */
public class GameNetworkService {

    private final ApiClient apiClient;

    /* Creates the lobby service client. */
    public GameNetworkService() {
        this.apiClient = new ApiClient();
    }

    /* Adds the user to matchmaking. */
    public CompletableFuture<HttpResponse<String>> joinLobby() {
        return apiClient.post("/lobby/join");
    }

    /* Checks the current matchmaking status. */
    public CompletableFuture<HttpResponse<String>> checkMatchStatus() {
        return apiClient.get("/lobby/status");
    }

    /* Removes the user from matchmaking. */
    public CompletableFuture<HttpResponse<String>> leaveLobby() {
        return apiClient.post("/lobby/leave");
    }
}
