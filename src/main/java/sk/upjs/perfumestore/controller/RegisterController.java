package sk.upjs.perfumestore.controller;

import javafx.collections.FXCollections;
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
import java.util.Locale;
import java.util.ResourceBundle;

public class RegisterController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private ComboBox<Locale> languageComboBox;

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
        languageComboBox.setItems(FXCollections.observableArrayList(Locale.ENGLISH, Locale.of("sk")));
        UIComponentConfigurator.setupCombox(languageComboBox, locale -> locale.getLanguage().toUpperCase());
        languageComboBox.setValue(sceneManager.getLocale());

        languageComboBox.valueProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue == null || newValue.equals(oldValue)) {
                return;
            }
            sceneManager.setLocale(newValue);
            try {
                Stage stage = (Stage) languageComboBox.getScene().getWindow();
                sceneManager.showLogin(stage);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to reload login screen", e);
            }
        });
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
            showAlert(resources.getString("common.error"), resources.getString("register.fillAll"));
            return;
        }
        if(!password.equals(confirmPassword)) {
            showAlert(resources.getString("common.error"), resources.getString("register.passwordsMismatch"));
            return;
        }

        try{
            UserAccount user = userAccountService.register(firstName,lastName,email,phone,password);

            Stage stage = (Stage) emailField.getScene().getWindow();

            sceneManager.showMainLayout(stage, user);

        }catch(BadRequestException e){
            showAlert(resources.getString("register.failed"), UIComponentConfigurator.errorText(e, resources));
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
        togglePasswordsButton.setText(resources.getString(visibility ? "register.hidePassButton" : "register.showPassButton"));
    }


    private void setPasswordFieldVisible(PasswordField hidden,TextField visible,boolean show) {
        visible.setVisible(show);
        visible.setManaged(show);
        hidden.setVisible(!show);
        hidden.setManaged(!show);
    }

}
