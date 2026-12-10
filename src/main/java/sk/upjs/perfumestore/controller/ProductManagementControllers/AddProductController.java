package sk.upjs.perfumestore.controller.ProductManagementControllers;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductService;

import java.math.BigDecimal;
import java.util.ResourceBundle;

public class AddProductController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private TextField nameField;

    @FXML
    private TextField brandField;

    @FXML
    private TextField volumeField;

    @FXML
    private TextField priceField;

    @FXML
    private TextField releaseYearField;

    @FXML
    private TextField pathField;

    @FXML
    private ComboBox<Product.CategoryType> categoryTypeComboBox;

    @FXML
    private ComboBox<Product.TargetAudience> targetAudienceComboBox;

    @FXML
    private TextArea descriptionArea;

    private final ProductService productService;

    public AddProductController(ProductService productService) {
        this.productService = productService;
    }

    @FXML
    private void initialize() {
        targetAudienceComboBox.setItems(FXCollections.observableArrayList(Product.TargetAudience.values()));
        categoryTypeComboBox.setItems(FXCollections.observableArrayList(Product.CategoryType.values()));
        UIComponentConfigurator.setupCombox(categoryTypeComboBox, category -> resources.getString("category." + category.name()));
        UIComponentConfigurator.setupCombox(targetAudienceComboBox, audience -> resources.getString("audience." + audience.name()));
    }

    @FXML
    void saveOnAction(ActionEvent event) {
        try{
            if (nameField.getText().isEmpty()
                    || brandField.getText().isEmpty()
                    || categoryTypeComboBox.getValue() == null
                    || targetAudienceComboBox.getValue() == null
                    || volumeField.getText().isBlank()
                    || priceField.getText().isBlank()
                    || releaseYearField.getText().isBlank()){
                throw new IllegalArgumentException("Fields cannot be empty");
            }

            Integer volume = Integer.parseInt(volumeField.getText().trim());
            BigDecimal price = new BigDecimal(priceField.getText().trim().replace(",", "."));
            Integer releaseYear = Integer.parseInt(releaseYearField.getText().trim());
            productService.createProduct(
                    nameField.getText(),
                    brandField.getText(),
                    categoryTypeComboBox.getValue(),
                    targetAudienceComboBox.getValue(),
                    volume,
                    price,
                    releaseYear,
                    descriptionArea.getText(),
                    pathField.getText()
            );
            cancelOnAction(event);
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, resources.getString("productEdit.invalidNumberHeader"), resources.getString("productEdit.invalidNumber"));
        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.ERROR, resources.getString("productEdit.invalidFields"), UIComponentConfigurator.errorText(e, resources));
        } catch (BadRequestException e) {
            showAlert(Alert.AlertType.ERROR, resources.getString("productEdit.imageNotFoundHeader"), resources.getString("productEdit.imageNotFound"));
        }
    }

    @FXML
    void cancelOnAction(ActionEvent event) {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }

    private void showAlert(Alert.AlertType type, String header, String content){
        Alert alert = UIComponentConfigurator.createAlert(type);
        alert.setTitle("PerfumeStore");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}