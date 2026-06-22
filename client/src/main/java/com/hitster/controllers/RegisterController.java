package com.hitster.controllers;

import com.hitster.client.utils.ErrorResponseParser;
import com.hitster.client.utils.ResponsiveScaler;
import com.hitster.client.utils.SceneNavigator;
import com.hitster.network.AuthNetworkService;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;

/* Controls the registration screen. */
public class RegisterController {

    @FXML
    private Button backButton;
    @FXML
    private TextField usernameField;
    @FXML
    private TextField emailField;
    @FXML
    private ImageView profileImageView;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField passwordTextField;
    @FXML
    private ImageView passwordEyeIcon;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private TextField confirmPasswordTextField;
    @FXML
    private ImageView confirmPasswordEyeIcon;
    @FXML
    private Button registerButton;
    @FXML
    private Text LoginHereText;

    private boolean isPasswordVisible = false;
    private boolean isConfirmPasswordVisible = false;
    private String selectedProfilePictureDataUrl;
    private final AuthNetworkService authService = new AuthNetworkService();

    @FXML 
    private AnchorPane rootPane;

    /* Sets up scaling and password visibility fields. */
    public void initialize() {
        ResponsiveScaler.bindToWidth(rootPane);
        if (passwordTextField != null && passwordField != null) {
            passwordTextField.textProperty().bindBidirectional(passwordField.textProperty());
            passwordEyeIcon.setImage(new Image(getClass().getResourceAsStream("/images/eyepurpleclosed.png")));
        }
        if (confirmPasswordTextField != null && confirmPasswordField != null) {
            confirmPasswordTextField.textProperty().bindBidirectional(confirmPasswordField.textProperty());
            confirmPasswordEyeIcon.setImage(new Image(getClass().getResourceAsStream("/images/eyepurpleclosed.png")));
        }

        if (LoginHereText != null) {
            LoginHereText.setOnMouseClicked(this::goToLogin);
        }
    }

    @FXML
    /* Lets the user choose a profile image. */
    void handleImageUpload(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Profile Picture");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );

        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(stage);

        if (selectedFile == null) {
            return;
        }

        try {
            selectedProfilePictureDataUrl = toImageDataUrl(selectedFile);
            Image image = new Image(new ByteArrayInputStream(decodeImageDataUrl(selectedProfilePictureDataUrl)));
            profileImageView.setImage(image);
        } catch (IOException | IllegalArgumentException e) {
            showAlert("Image Error", "Could not read the selected profile picture.");
            return;
        }

        profileImageView.setVisible(true);
        profileImageView.setManaged(true);
    }

    @FXML
    /* Sends the account registration request. */
    void handleRegister(ActionEvent event) {
        String username = usernameField.getText() == null ? null : usernameField.getText().trim();
        String email = emailField.getText() == null ? null : emailField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();
        String pictureDataUrl = selectedProfilePictureDataUrl;

        if (username == null || username.isEmpty() || email == null || email.isEmpty() ||
                password == null || password.isEmpty() || confirmPassword == null || confirmPassword.isEmpty()) {
            showAlert("Error", "Please fill in all fields.");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showAlert("Error", "Passwords do not match!");
            return;
        }

        registerButton.setDisable(true);
        registerButton.setText("REGISTERING...");

        authService.register(username, email, password, pictureDataUrl).thenAccept(response -> {
            Platform.runLater(() -> {
                registerButton.setDisable(false);
                registerButton.setText("CREATE ACCOUNT");

                if (response.statusCode() == 200) {
                    showInformation("Success", "Your account has been created. Please log in.", Alert.AlertType.INFORMATION);
                    SceneNavigator.loadScene(SceneNavigator.LOGIN_SCREEN);
                } else {
                    String errorMessage = ErrorResponseParser.getErrorMessage(response.body(), "Registration failed.");
                    showAlert("Registration Failed", errorMessage);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> {
                registerButton.setDisable(false);
                registerButton.setText("CREATE ACCOUNT");
                showAlert("Connection Error", "Could not reach the server. Is it running?\n" + ex.getMessage());
            });
            return null;
        });
    }

    @FXML
    /* Toggles the main password visibility. */
    void togglePasswordVisibility(MouseEvent event) {
        isPasswordVisible = !isPasswordVisible;
        if (isPasswordVisible) {
            passwordTextField.setVisible(true);
            passwordField.setVisible(false);
            passwordEyeIcon.setImage(new Image(getClass().getResourceAsStream("/images/eyepurpleopen.png")));
        } else {
            passwordTextField.setVisible(false);
            passwordField.setVisible(true);
            passwordEyeIcon.setImage(new Image(getClass().getResourceAsStream("/images/eyepurpleclosed.png")));
        }
    }

    @FXML
    /* Toggles the confirm password visibility. */
    void toggleConfirmPasswordVisibility(MouseEvent event) {
        isConfirmPasswordVisible = !isConfirmPasswordVisible;
        if (isConfirmPasswordVisible) {
            confirmPasswordTextField.setVisible(true);
            confirmPasswordField.setVisible(false);
            confirmPasswordEyeIcon.setImage(new Image(getClass().getResourceAsStream("/images/eyepurpleopen.png")));
        } else {
            confirmPasswordTextField.setVisible(false);
            confirmPasswordField.setVisible(true);
            confirmPasswordEyeIcon.setImage(new Image(getClass().getResourceAsStream("/images/eyepurpleclosed.png")));
        }
    }

    @FXML
    /* Opens the login screen. */
    void goToLogin(MouseEvent event) {
        SceneNavigator.loadScene(SceneNavigator.LOGIN_SCREEN);
    }

    @FXML
    /* Goes back to the login screen. */
    void handleBack(ActionEvent event) {
        SceneNavigator.loadScene(SceneNavigator.LOGIN_SCREEN);
    }

    /* Shows an error alert. */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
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

    /* Shows a non-error alert. */
    private void showInformation(String title, String message, Alert.AlertType alertType) {
        Alert alert = new Alert(alertType);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
