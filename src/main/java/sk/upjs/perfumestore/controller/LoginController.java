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

public class LoginController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private ComboBox<Locale> languageComboBox;

    @FXML
    private Hyperlink createAccountHyperLink;

    @FXML
    private TextField loginEmailTextField;

    @FXML
    private PasswordField loginPasswordTextField;

    @FXML
    private TextField loginPasswordVisibleField;

    @FXML
    private Button signInButton;

    @FXML
    private Button togglePasswordButton;

    private final UserAccountService userAccountService;
    private final SceneManager sceneManager;
    private boolean visible;


    @FXML
    public void initialize() {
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
        loginPasswordTextField.textProperty().bindBidirectional(loginPasswordVisibleField.textProperty());

    }
    public LoginController(UserAccountService userAccountService, SceneManager sceneManager) {
        this.userAccountService = userAccountService;
        this.sceneManager = sceneManager;
    }

    @FXML
    void createAccountHyperLinkOnAction(ActionEvent event) throws IOException {
        Stage stage = (Stage) createAccountHyperLink.getScene().getWindow();
        sceneManager.showRegister(stage);
    }

    @FXML
    void signInButtonOnAction(ActionEvent event) {
        var loginEmail = loginEmailTextField.getText();
        var loginPassword = loginPasswordTextField.getText();

        if (loginEmail.isBlank() ||  loginPassword.isBlank()) {
            showAlert(Alert.AlertType.ERROR, resources.getString("common.error"), resources.getString("login.fillAll"));
            return;
        }

        try {
            UserAccount user = userAccountService.login(loginEmail, loginPassword);

            Stage stage = (Stage) signInButton.getScene().getWindow();
            sceneManager.showMainLayout(stage, user);

        } catch (BadRequestException e) {
            showAlert(Alert.AlertType.ERROR, resources.getString("common.error"), resources.getString("login.invalid"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @FXML
    void togglePasswordAction(ActionEvent event) {
        visible = !visible;
        setPasswordFieldVisible(loginPasswordTextField,loginPasswordVisibleField,visible);
        togglePasswordButton.setText(resources.getString(visible ? "login.hidePassButton" : "login.showPassButton"));
    }

    private void setPasswordFieldVisible(PasswordField hidden,TextField visible,boolean show) {
        visible.setVisible(show);
        visible.setManaged(show);
        hidden.setVisible(!show);
        hidden.setManaged(!show);
    }

    private void showAlert(Alert.AlertType type, String header, String message) {
        Alert alert = UIComponentConfigurator.createAlert(type);
        alert.setTitle("PerfumeStore");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
