package sk.upjs.perfumestore.controller.ProductManagementControllers;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductService;
import sk.upjs.perfumestore.product.productImage.ProductImageService;

import java.math.BigDecimal;

public class AddProductController {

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
    private final ProductImageService productImageService;

    public AddProductController(ProductService productService, ProductImageService productImageService) {
        this.productService = productService;
        this.productImageService = productImageService;
    }

    @FXML
    private void initialize() {
        targetAudienceComboBox.setItems(FXCollections.observableArrayList(Product.TargetAudience.values()));
        categoryTypeComboBox.setItems(FXCollections.observableArrayList(Product.CategoryType.values()));
    }

    @FXML
    void saveOnAction(ActionEvent event) {
        try{
            Integer volume = Integer.parseInt(volumeField.getText().trim());
            BigDecimal price = new BigDecimal(priceField.getText().trim().replace(",", "."));
            Integer releaseYear = Integer.parseInt(releaseYearField.getText().trim());
            Product createdProduct = productService.createProduct(
                    nameField.getText(),
                    brandField.getText(),
                    categoryTypeComboBox.getValue(),
                    targetAudienceComboBox.getValue(),
                    volume,
                    price,
                    releaseYear,
                    descriptionArea.getText()
            );
            productImageService.save(createdProduct.id(), pathField.getText());
            cancelOnAction(event);
        }catch(NumberFormatException e){
            showAlert(Alert.AlertType.ERROR,"Invalid price format",e.getMessage());
        }catch(IllegalArgumentException e){
            showAlert(Alert.AlertType.ERROR,"Invalid price",e.getMessage());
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