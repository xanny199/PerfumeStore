package sk.upjs.perfumestore.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import lombok.Getter;
import org.springframework.dao.DataAccessException;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductService;
import sk.upjs.perfumestore.supply.StockSupply;
import sk.upjs.perfumestore.supply.StockSupplyService;

import java.math.BigDecimal;
import java.time.LocalDate;

public class SupplyEditController {

    @FXML
    private ComboBox<Product> productComboBox;

    @FXML
    private TextField supplierNameField;

    @FXML
    private TextField quantityField;

    @FXML
    private DatePicker supplyDatePicker;

    @FXML
    private TextField purchasePriceField;

    @FXML
    private Button cancelButton;

    @FXML
    private Button saveSupplyButton;

    private final ProductService productService;
    private final StockSupplyService stockSupplyService;

    @Getter
    private boolean created = false;

    public SupplyEditController(ProductService productService, StockSupplyService stockSupplyService) {
        this.productService = productService;
        this.stockSupplyService = stockSupplyService;
    }

    public void setSelectedProduct(Product selectedProduct) {

        Product product = productComboBox.getItems().stream()
                .filter(item -> item.id().equals(selectedProduct.id()))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("The selected product is no longer available."));

        productComboBox.setValue(product);
        productComboBox.setDisable(true);

        supplyDatePicker.setValue(LocalDate.now());

        stockSupplyService.findLatestStockSupply(selectedProduct.id())
                .ifPresent(latestSupply -> {
                    supplierNameField.setText(latestSupply.supplierName());
                    purchasePriceField.setText(
                            latestSupply.purchasePrice().toString()
                    );
                });
    }

    @FXML
    void initialize() {
        productComboBox.getItems().setAll(productService.getAllProducts());
        UIComponentConfigurator.setupCombox(productComboBox, Product::name);
    }

    private void closeWindow() {
        ((Stage) supplierNameField.getScene().getWindow()).close();
    }

    @FXML
    void cancelButtonOnAction(ActionEvent event) {
        closeWindow();
    }

    @FXML
    void saveSupplyButtonOnAction(ActionEvent event) {
        Product product = productComboBox.getValue();
        if (product == null) {
            showError("Select a product");
            return;
        }

        int quantity;
        BigDecimal supplyPrice;
        try {
            quantity = Integer.parseInt(quantityField.getText().trim());
            supplyPrice = new BigDecimal(purchasePriceField.getText().trim());
        } catch (NumberFormatException e) {
            showError("Enter a whole quantity and a valid purchase price");
            return;
        }

        try {
            supplyDatePicker.commitValue();
        } catch (RuntimeException exception) {
            showError("Enter a valid supply date.");
            return;
        }

        try {
            stockSupplyService.receiveSupply(product.id(), supplierNameField.getText().trim(), quantity, supplyDatePicker.getValue(), supplyPrice);
            created = true;
            closeWindow();
        } catch (BadRequestException exception) {
            showError(exception.getMessage());
        } catch (DataAccessException exception) {
            showError("Could not save the supply. Check the stock and try again.");
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Perfume Store");
        alert.setHeaderText("Cannot save supply");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
