package com.hitster.controllers;

import com.hitster.client.utils.ErrorResponseParser;
import com.hitster.client.utils.ResponsiveScaler;
import com.hitster.client.utils.SceneNavigator;
import com.hitster.dto.user.MatchHistoryDTO;
import com.hitster.dto.user.UserProfileResponseDTO;
import com.hitster.network.UserNetworkService;
import com.hitster.session.UserSession;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Optional;

import com.google.gson.Gson;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.FileChooser;

/* Controls the profile screen. */
public class ProfileController {

    @FXML
    private Button backButton;

    @FXML
    private TableColumn<MatchHistoryDTO, String> dateCol;

    @FXML
    private Label emailLabel;

    @FXML
    private TableView<MatchHistoryDTO> matchHistoryTable;

    @FXML
    private TableColumn<MatchHistoryDTO, String> opponentCol;

    @FXML
    private ImageView profileImageView;

    @FXML
    private TableColumn<MatchHistoryDTO, String> resultCol;

    @FXML
    private Label totalWinsLabel;

    @FXML
    private Label usernameLabel;

    @FXML
    private Label winRateLabel;

    private final UserNetworkService userNetworkService = new UserNetworkService();
    private final Gson gson = new Gson();
    private String currentProfilePictureDataUrl;

    @FXML
    private AnchorPane rootPane;

    /* Sets up the profile table and loads profile data. */
    public void initialize() {
        ResponsiveScaler.bindToWidth(rootPane);
        opponentCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().enemyUsername()));

        dateCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().date()));

        resultCol.setCellValueFactory(
                cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().gameStatus()));

        loadUserProfile();
    }

    /* Loads the current user's profile. */
    private void loadUserProfile() {
        userNetworkService.getUserProfile().thenAccept(response -> {
            UserProfileResponseDTO userProfile = gson.fromJson(response.body(), UserProfileResponseDTO.class);

            Platform.runLater(() -> {
                applyUserProfile(userProfile);
            });

        }).exceptionally(ex -> {
            ex.printStackTrace();
            return null;
        });
    }

    /* Applies profile data to the screen. */
    private void applyUserProfile(UserProfileResponseDTO userProfile) {
        if (userProfile == null) {
            return;
        }

        currentProfilePictureDataUrl = userProfile.profilePictureDataUrl();

        if (usernameLabel != null)
            usernameLabel.setText(userProfile.username());
        if (emailLabel != null)
            emailLabel.setText(userProfile.email());
        if (totalWinsLabel != null)
            totalWinsLabel.setText(String.valueOf(userProfile.totalWins()));
        if (winRateLabel != null)
            winRateLabel.setText(String.format("%.1f%%", userProfile.winRate()));
        setProfileImage(currentProfilePictureDataUrl);

        if (userProfile.matchHistory() != null) {
            ObservableList<MatchHistoryDTO> tableData = FXCollections
                    .observableArrayList(userProfile.matchHistory());
            matchHistoryTable.setItems(tableData);
        }
    }

    /* Updates the profile picture view. */
    private void setProfileImage(String profilePictureDataUrl) {
        if (profileImageView == null) {
            return;
        }

        if (profilePictureDataUrl == null || profilePictureDataUrl.trim().isEmpty()) {
            profileImageView.setImage(null);
            return;
        }

        try {
            String imageDataUrl = profilePictureDataUrl.trim();
            if (!imageDataUrl.startsWith("data:image/")) {
                profileImageView.setImage(null);
                return;
            }

            profileImageView.setImage(new Image(new ByteArrayInputStream(decodeImageDataUrl(imageDataUrl))));
        } catch (IllegalArgumentException e) {
            e.printStackTrace();
        }
    }

    @FXML
    /* Goes back to the lobby screen. */
    void handleBack(ActionEvent event) {
        SceneNavigator.loadScene(SceneNavigator.LOBBY_SCREEN);
    }

    @FXML
    /* Opens a dialog to edit the username. */
    void handleEditUsername(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog(usernameLabel.getText());
        dialog.setTitle("Edit Username");
        dialog.setHeaderText("Choose a new username");
        dialog.setContentText("Username:");

        Optional<String> result = dialog.showAndWait();

        result.ifPresent(newUsername -> {
            String username = newUsername.trim();
            if (!username.isEmpty() && !username.equals(usernameLabel.getText())) {
                sendUpdateRequest(username, emailLabel.getText());
            }
        });
    }

    @FXML
    /* Opens a dialog to edit the email. */
    void handleEditEmail(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog(emailLabel.getText());
        dialog.setTitle("Edit Email");
        dialog.setHeaderText("Enter your new email address");
        dialog.setContentText("Email:");

        Optional<String> result = dialog.showAndWait();

        result.ifPresent(newEmail -> {
            String email = newEmail.trim();
            if (!email.isEmpty() && !email.equals(emailLabel.getText())) {
                sendUpdateRequest(usernameLabel.getText(), email);
            }
        });
    }

    /* Sends updated profile text fields to the server. */
    private void sendUpdateRequest(String newUsername, String newEmail) {
        userNetworkService.updateProfileDetails(newUsername, newEmail, currentProfilePictureDataUrl).thenAccept(response -> {
            Platform.runLater(() -> {
                if (response.statusCode() == 200) {
                    UserProfileResponseDTO userProfile = gson.fromJson(response.body(), UserProfileResponseDTO.class);
                    applyUserProfile(userProfile);
                } else {
                    String errorMessage = ErrorResponseParser.getErrorMessage(response.body(),
                            "Failed to update profile.");
                    showErrorAlert("Update Failed", errorMessage);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> showErrorAlert("Network Error", "Could not connect to the server."));
            return null;
        });
    }

    @FXML
    /* Confirms and deletes the account. */
    private void onDeleteAccountClick() {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Delete Account");
        confirmAlert.setHeaderText("Are you sure you want to delete your account?");
        confirmAlert.setContentText("This action is final and your game data cannot be restored.");

        confirmAlert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                userNetworkService.deleteAccount().thenAccept(httpResponse -> {
                    Platform.runLater(() -> {
                        if (httpResponse.statusCode() == 200) {
                            handleDeletionSuccess();
                        } else {
                            showErrorAlert("Deletion Error",
                                    "The server failed to delete the account. Please try again later.");
                        }
                    });
                }).exceptionally(ex -> {
                    Platform.runLater(() -> showErrorAlert("Network Error", "Could not connect to the server."));
                    return null;
                });
            }
        });
    }

    /* Clears the session after account deletion. */
    private void handleDeletionSuccess() {
        UserSession.getInstance().cleanUserSession();
        SceneNavigator.loadScene(SceneNavigator.LOGIN_SCREEN);
    }

    /* Shows an error alert. */
    private void showErrorAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    /* Opens the image picker from the profile image. */
    void handleUploadImage(MouseEvent event) {
        openProfileImageChooser();
    }

    @FXML
    /* Opens the image picker from the upload button. */
    void handleUploadImageButton(ActionEvent event) {
        openProfileImageChooser();
    }

    /* Lets the user choose and upload a profile image. */
    private void openProfileImageChooser() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Profile Picture");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        File selectedFile = fileChooser.showOpenDialog(rootPane.getScene().getWindow());
        if (selectedFile == null) {
            return;
        }

        String profilePictureDataUrl;
        try {
            profilePictureDataUrl = toImageDataUrl(selectedFile);
        } catch (IOException e) {
            showErrorAlert("Image Error", "Could not read the selected image.");
            return;
        }

        userNetworkService.updateProfileImage(usernameLabel.getText(), emailLabel.getText(), profilePictureDataUrl)
                .thenAccept(response -> Platform.runLater(() -> {
            if (response.statusCode() == 200) {
                UserProfileResponseDTO userProfile = gson.fromJson(response.body(), UserProfileResponseDTO.class);
                applyUserProfile(userProfile);
            } else {
                String errorMessage = ErrorResponseParser.getErrorMessage(response.body(),
                        "Failed to update profile image.");
                showErrorAlert("Update Failed", errorMessage);
            }
        })).exceptionally(ex -> {
            Platform.runLater(() -> showErrorAlert("Network Error", "Could not connect to the server."));
            return null;
        });
    }

    /* Converts an image file to a data URL. */
    private String toImageDataUrl(File imageFile) throws IOException {
        String mimeType = Files.probeContentType(imageFile.toPath());
        if (mimeType == null || !mimeType.startsWith("image/")) {
            mimeType = "image/png";
        }

        String base64Image = Base64.getEncoder().encodeToString(Files.readAllBytes(imageFile.toPath()));
        return "data:" + mimeType + ";base64," + base64Image;
    }

    /* Decodes a data URL image body. */
    private byte[] decodeImageDataUrl(String imageDataUrl) {
        int commaIndex = imageDataUrl.indexOf(',');
        if (commaIndex < 0) {
            throw new IllegalArgumentException("Invalid image data URL.");
        }

        return Base64.getDecoder().decode(imageDataUrl.substring(commaIndex + 1).trim());
    }
}
