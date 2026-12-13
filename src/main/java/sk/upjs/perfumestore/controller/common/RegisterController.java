package sk.upjs.perfumestore.controller.common;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.config.SceneManager;
import sk.upjs.perfumestore.user.UserAccount;
import sk.upjs.perfumestore.user.UserAccountService;


import java.io.IOException;

public class RegisterController {
    @FXML
    private TextField firstNameField;

    @FXML
    private TextField lastNameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField phoneField;

    @FXML
    private TextField passwordVisibleField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField confirmPasswordVisibleField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Button togglePasswordsButton;

    private final UserAccountService userAccountService;

    private final SceneManager sceneManager;

    private boolean visibility;
    public RegisterController(UserAccountService userAccountService, SceneManager sceneManager) {
        this.userAccountService = userAccountService;
        this.sceneManager = sceneManager;
    }

    @FXML
    private void initialize() {
        passwordField.textProperty().bindBidirectional(passwordVisibleField.textProperty());
        confirmPasswordField.textProperty().bindBidirectional(confirmPasswordVisibleField.textProperty());
    }

    private void showAlert(String header, String message) {
        Alert alert = UIComponentConfigurator.createAlert(Alert.AlertType.ERROR);
        alert.setTitle("PerfumeStore");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    void createAccountAction(ActionEvent event) {
        String firstName = firstNameField.getText();
        String lastName = lastNameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if(firstName.isBlank() || lastName.isBlank() || email.isBlank() || password.isBlank() ||  confirmPassword.isBlank()) {
            showAlert("Error","Please fill all required fields");
            return;
        }
        if(!password.equals(confirmPassword)) {
            showAlert("Error","Passwords do not match");
            return;
        }

        try{
            UserAccount user = userAccountService.register(firstName,lastName,email,phone,password);

            Stage stage = (Stage) emailField.getScene().getWindow();

            sceneManager.showMainLayout(stage, user);

        }catch(BadRequestException e){
            showAlert("Registration failed",e.getMessage());
        }catch(IOException e){
            throw new RuntimeException(e);
        }
    }

    @FXML
    void backToLoginAction(ActionEvent event) throws IOException {
        Stage stage = (Stage) emailField.getScene().getWindow();
        sceneManager.showLogin(stage);
    }

    @FXML
    void togglePasswordsAction(ActionEvent event) {
        visibility = !visibility;
        setPasswordFieldVisible(passwordField,passwordVisibleField,visibility);
        setPasswordFieldVisible(confirmPasswordField,confirmPasswordVisibleField,visibility);
        togglePasswordsButton.setText(visibility ? "Hide Pass" : "Show Pass");
    }


    private void setPasswordFieldVisible(PasswordField hidden,TextField visible,boolean show) {
        visible.setVisible(show);
        visible.setManaged(show);
        hidden.setVisible(!show);
        hidden.setManaged(!show);
    }

}
