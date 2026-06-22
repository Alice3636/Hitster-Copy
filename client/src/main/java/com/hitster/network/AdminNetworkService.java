package com.hitster.network;

import com.hitster.dto.admin.AddSongRequestDTO;
import com.hitster.dto.admin.DeleteSongsRequestDTO;
import com.hitster.dto.admin.DeleteUsersRequestDTO;
import com.hitster.dto.admin.UpdateSongRequestDTO;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/* Calls administrator user and song endpoints. */
public class AdminNetworkService {

    private final ApiClient apiClient;

    /* Creates the admin service client. */
    public AdminNetworkService() {
        this.apiClient = new ApiClient();
    }

    /* Gets all users for the admin table. */
    public CompletableFuture<HttpResponse<String>> getAllUsers() {
        return apiClient.get("/admin/users");
    }

    /* Deletes selected user accounts. */
    public CompletableFuture<HttpResponse<String>> deleteUsers(List<Long> userIds) {
        DeleteUsersRequestDTO requestDTO = new DeleteUsersRequestDTO(userIds);
        return apiClient.delete("/admin/users", requestDTO);
    }

    /* Gets all songs for the admin table. */
    public CompletableFuture<HttpResponse<String>> getAllSongs() {
        return apiClient.get("/admin/songs");
    }

    /* Uploads a new song with its audio file. */
    public CompletableFuture<HttpResponse<String>> addSong(AddSongRequestDTO requestDTO) {
        return apiClient.postMultipart(
                "/admin/songs",
                List.of(
                        new ApiClient.MultipartTextPart("title", requestDTO.title()),
                        new ApiClient.MultipartTextPart("artist", requestDTO.artist()),
                        new ApiClient.MultipartTextPart("releaseYear", String.valueOf(requestDTO.releaseYear()))
                ),
                new ApiClient.MultipartFilePart("file", requestDTO.audioFile())
        );
    }

    /* Updates an existing song. */
    public CompletableFuture<HttpResponse<String>> updateSong(long songId, UpdateSongRequestDTO requestDTO) {
        return apiClient.put("/admin/songs/" + songId, requestDTO);
    }

    /* Deletes selected songs. */
    public CompletableFuture<HttpResponse<String>> deleteSongs(List<Long> songIds) {
        DeleteSongsRequestDTO requestDTO = new DeleteSongsRequestDTO(songIds);
        return apiClient.delete("/admin/songs", requestDTO);
    }
}
