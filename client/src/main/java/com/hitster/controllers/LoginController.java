package com.hitster.controllers;

import com.google.gson.Gson;
import com.hitster.client.utils.ErrorResponseParser;
import com.hitster.client.utils.ResponsiveScaler;
import com.hitster.client.utils.SceneNavigator;
import com.hitster.dto.auth.LoginResponseDTO;
import com.hitster.network.AuthNetworkService;
import com.hitster.session.UserSession;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.text.Text;

/* Controls the login screen. */
public class LoginController {

    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private TextField passwordTextField;
    @FXML
    private ImageView passwordEyeIcon;
    @FXML
    private Button loginButton;
    @FXML
    private Text RegisterHereText;

    private boolean isPasswordVisible = false;
    private final AuthNetworkService authService = new AuthNetworkService();

    @FXML
    private AnchorPane rootPane;

    /* Sets up scaling and password visibility fields. */
    public void initialize() {
        ResponsiveScaler.bindToWidth(rootPane);
        passwordTextField.textProperty().bindBidirectional(passwordField.textProperty());
        passwordEyeIcon.setImage(new Image(getClass().getResourceAsStream("/images/eyepurpleclosed.png")));
    }

    @FXML
    /* Sends the login request. */
    void handleLogin(ActionEvent event) {
        String email = emailField.getText() == null ? null : emailField.getText().trim();
        String password = passwordField.getText();

        if (email == null || email.trim().isEmpty() || password == null || password.trim().isEmpty()) {
            showAlert("Validation Error", "Email and password are required.");
            return;
        }

        loginButton.setDisable(true);
        loginButton.setText("LOGGING IN...");

        authService.login(email, password).thenAccept(response -> {
            Platform.runLater(() -> {
                loginButton.setDisable(false);
                loginButton.setText("LOGIN");

                if (response.statusCode() == 200) {
                    try {
                        Gson gson = new Gson();
                        LoginResponseDTO loginResponse = gson.fromJson(response.body(), LoginResponseDTO.class);

                        UserSession.getInstance().setToken(loginResponse.token());
                        UserSession.getInstance().setUserName(loginResponse.username());
                        UserSession.getInstance().setIsAdmin(loginResponse.isAdmin());
                        UserSession.getInstance().setUserId(loginResponse.userId());

                        SceneNavigator.loadScene(SceneNavigator.LOBBY_SCREEN);

                    } catch (Exception e) {
                        e.printStackTrace();
                        showAlert("Error", "Failed to parse login response.");
                    }
                } else {
                    String errorMessage = ErrorResponseParser.getErrorMessage(response.body(),
                            "Invalid email or password.");
                    showAlert("Login Failed", errorMessage);
                }
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> {
                loginButton.setDisable(false);
                loginButton.setText("LOGIN");
                showAlert("Connection Error", "Could not reach the server.\n" + ex.getMessage());
            });
            return null;
        });
    }

    @FXML
    /* Toggles the password text visibility. */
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
    /* Opens the registration screen. */
    void goToRegister(MouseEvent event) {
        SceneNavigator.loadScene(SceneNavigator.REGISTER_SCREEN);
    }

    /* Shows an error alert. */
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    /* Opens the password recovery screen. */
    void goToForgotPassword(MouseEvent event) {
        SceneNavigator.loadScene(SceneNavigator.FORGOT_PASSWORD_SCREEN);
    }
}
