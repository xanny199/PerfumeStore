package sk.upjs.perfumestore.controller.StockManagementControllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import lombok.Getter;
import org.springframework.dao.DataAccessException;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.supply.StockSupplyService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ResourceBundle;

public class SupplyEditController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private Label productLabel;

    @FXML
    private TextField supplierNameField;

    @FXML
    private TextField quantityField;

    @FXML
    private DatePicker supplyDatePicker;

    @FXML
    private TextField purchasePriceField;

    private final StockSupplyService stockSupplyService;

    private Product selectedProduct;
    @Getter
    private boolean created = false;

    public SupplyEditController(StockSupplyService stockSupplyService) {
        this.stockSupplyService = stockSupplyService;
    }

    public void setSelectedProduct(Product selectedProduct) {
        this.selectedProduct = selectedProduct;
        productLabel.setText(this.selectedProduct.name() + " (" + this.selectedProduct.brand() + " - " + this.selectedProduct.volumeML() + "ML)");
        supplyDatePicker.setValue(LocalDate.now());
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
        Long productId = selectedProduct == null ? null : selectedProduct.id();

        try {
            stockSupplyService.receiveSupply(
                    productId,
                    supplierNameField.getText().strip(),
                    quantityField.getText().strip(),
                    supplyDatePicker.getValue(),
                    purchasePriceField.getText().strip()
            );
        } catch (BadRequestException exception) {
            showError(UIComponentConfigurator.errorText(exception, resources));
            return;
        } catch (DataAccessException exception) {
            showError("Could not save the supply. Please try again.");
            return;
        }

        created = true;
        closeWindow();
    }

    private void showError(String message) {
        Alert alert = UIComponentConfigurator.createAlert(Alert.AlertType.ERROR);
        alert.setTitle("Perfume Store");
        alert.setHeaderText(resources.getString("supply.cannotSave"));
        alert.setContentText(message);
        alert.showAndWait();
    }
}
