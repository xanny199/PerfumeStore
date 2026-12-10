package sk.upjs.perfumestore.controller.EmployeeManagementControllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import lombok.Getter;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.user.UserAccountService;

public class EmployeeEditController {

    @FXML
    private TextField firstNameField;

    @FXML
    private TextField lastNameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField phoneField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private TextField passwordVisibleField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private TextField confirmPasswordVisibleField;

    @FXML
    private Button showPassButton;

    private final UserAccountService userAccountService;

    @Getter
    private boolean created = false;
    private boolean paswordsVisible = false;

    public EmployeeEditController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @FXML
    void initialize() {
        passwordField.textProperty().bindBidirectional(passwordVisibleField.textProperty());
        confirmPasswordField.textProperty().bindBidirectional(confirmPasswordVisibleField.textProperty());

        setPasswordFieldVisibility(passwordField, passwordVisibleField, false);
        setPasswordFieldVisibility(confirmPasswordField, confirmPasswordVisibleField, false);
    }

    @FXML
    void showPassButtonOnAction(ActionEvent event) {
        paswordsVisible = !paswordsVisible;
        setPasswordFieldVisibility(passwordField, passwordVisibleField, paswordsVisible);
        setPasswordFieldVisibility(confirmPasswordField, confirmPasswordVisibleField, paswordsVisible);
        showPassButton.setText(paswordsVisible ? "Hide pass" : "Show pass");
    }

    @FXML
    void cancelButtonOnAction(ActionEvent event) {
        closeWindow();
    }

    @FXML
    void createCashierButtonOnAction(ActionEvent event) {
        String password = passwordField.getText();

        if (!password.equals(confirmPasswordField.getText())) {
            showError("Passwords do not match");
            return;
        }

        try {
            userAccountService.createEmployeeAccount(
                    firstNameField.getText(),
                    lastNameField.getText(),
                    emailField.getText(),
                    phoneField.getText(),
                    password
            );

            created = true;

            closeWindow();

        } catch (BadRequestException | IllegalArgumentException e) {
            showError(e.getMessage());
        }
    }

    private void closeWindow() {
        var stage = (Stage) firstNameField.getScene().getWindow();
        stage.close();
    }

    private void setPasswordFieldVisibility(PasswordField hidden, TextField visible, boolean show) {
        visible.setVisible(show);
        visible.setManaged(show);
        hidden.setVisible(!show);
        hidden.setManaged(!show);
    }

    private void showError(String message) {
        Alert alert = UIComponentConfigurator.createAlert(Alert.AlertType.ERROR);
        alert.setTitle("PerfumesTore");
        alert.setHeaderText("Cannot create cashier");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
