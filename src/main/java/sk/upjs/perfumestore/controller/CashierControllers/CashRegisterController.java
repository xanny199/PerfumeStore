package sk.upjs.perfumestore.controller.CashierControllers;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductService;
import sk.upjs.perfumestore.transaction.SaleTransactionService;
import sk.upjs.perfumestore.user.UserAccount;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.IllegalFormatException;
import java.util.Map;
import java.util.ResourceBundle;

public class CashRegisterController  {

    @FXML
    private ResourceBundle resources;

    @FXML
    private TableColumn<Product, BigDecimal> itemTotalColumn;

    @FXML
    private TableColumn<Product, BigDecimal> priceColumn;

    @FXML
    private TableColumn<Product, String> productColumn;

    @FXML
    private TableColumn<Product, Integer> volumeColumn;

    @FXML
    private TableColumn<Product, Integer> quantityColumn;

    @FXML
    private TableColumn<Product, Void> actionColumn;

    @FXML
    private TableView<Product> saleItemsTable;

    @FXML
    private ComboBox<Product> productComboBox;

    @FXML
    private Label totalAmountLabel;


    private final ProductService productService;

    private final SaleTransactionService saleTransactionService;

    private UserAccount currentUserAccount;

    private final ObservableList<Product> availableProducts =
            FXCollections.observableArrayList();

    private final ObservableList<Product> saleProducts =
            FXCollections.observableArrayList();

    private final Map<Long, Integer> quantities = new HashMap<>();

    public CashRegisterController(ProductService productService, SaleTransactionService saleTransactionService) {
        this.productService = productService;
        this.saleTransactionService = saleTransactionService;
    }

    public void setCurrentUserAccount(UserAccount user) {
        this.currentUserAccount = user;
    }

    @FXML
    void initialize() {
        availableProducts.setAll(productService.getAllAvailableProducts());

        productComboBox.setItems(availableProducts);
        UIComponentConfigurator.setupCombox(productComboBox, product -> product.name() + " (" + product.volumeML() + ")");

        saleItemsTable.setItems(saleProducts);

        saleItemsTable.setFixedCellSize(40);

        saleItemsTable.prefHeightProperty().bind(
                Bindings.createDoubleBinding(
                        () -> Math.min(
                                324.0,
                                Math.max(86.0, saleProducts.size() * 40.0 + 46.0)
                        ),
                        saleProducts
                )
        );

        initializeTable();
        updateTotalAmount();
    }

    private void initializeTable() {
        productColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(data.getValue().name())
        );

        volumeColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(data.getValue().volumeML())
        );
        UIComponentConfigurator.setupVolumeColumn(volumeColumn);

        quantityColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(quantities.getOrDefault(data.getValue().id(), 0))
        );
        setupQuantityColumn(quantityColumn);

        priceColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(data.getValue().price())
        );
        UIComponentConfigurator.setupMoneyColumn(priceColumn);

        itemTotalColumn.setCellValueFactory(data -> {
            Product product = data.getValue();
            int count = quantities.getOrDefault(product.id(), 1);

            BigDecimal total = product.price().multiply(BigDecimal.valueOf(count));
            return new ReadOnlyObjectWrapper<>(total);
        });
        UIComponentConfigurator.setupMoneyColumn(itemTotalColumn);

        setupActionColumn(actionColumn);
    }

    @FXML
    void addButtonOnAction(ActionEvent event) {
        Product selectedProduct = productComboBox.getValue();
        if (selectedProduct == null) {
            showAlert(Alert.AlertType.ERROR, "Empty Choice", "Please select a product to be added");
            return;
        }

        int count = quantities.getOrDefault(selectedProduct.id(), 0);
        if (!productService.isAvaliableCountForCurrentStock(selectedProduct, count + 1)) {
            showAlert(Alert.AlertType.ERROR, "Insufficient stock",
                    "Only " + selectedProduct.currentStock() + " units are available.");
            return;
        }

        quantities.put(selectedProduct.id(), count + 1);
        if (count == 0) saleProducts.add(selectedProduct);
        saleItemsTable.refresh();
        updateTotalAmount();
    }

    @FXML
    void clearSaleButtonOnAction(ActionEvent event) {
        saleProducts.clear();
        quantities.clear();
        productComboBox.setValue(null);
        updateTotalAmount();
    }

    @FXML
    void completeSaleButtonOnAction(ActionEvent event) {
        if (saleProducts.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, resources.getString("common.error"), resources.getString("cashRegister.noProducts"));
            return;
        }

        try {
            saleTransactionService.completeInStoreSale(currentUserAccount.id(), saleProducts, quantities);
            saleProducts.clear();
            quantities.clear();
            productComboBox.setValue(null);
            updateTotalAmount();

            showAlert(Alert.AlertType.INFORMATION, resources.getString("common.success"), resources.getString("cashRegister.saleCompleted"));
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, resources.getString("common.error"), UIComponentConfigurator.errorText(e, resources));
        }
    }

    @FXML
    void resetComboxButtonOnAction(ActionEvent event) {productComboBox.setValue(null);}


    private void setupQuantityColumn(TableColumn<Product, Integer> column) {
        column.setCellFactory(col -> new TableCell<>() {

            private final TextField quantityField = new TextField();

            @Override
            protected void updateItem(Integer quantity, boolean empty) {
                super.updateItem(quantity, empty);

                if (empty || quantity == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                quantityField.setPrefWidth(65);
                quantityField.setText(String.valueOf(quantity));
                quantityField.setOnAction(event -> saveQuantity(this, quantityField));

                setText(null);
                setGraphic(quantityField);
            }
        });
    }

    private void setupActionColumn(TableColumn<Product, Void> column) {
        column.setCellFactory(col -> new TableCell<>() {

            private final Button removeButton = new Button(resources.getString("common.remove"));
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(removeButton);

                    removeButton.getStyleClass().add("secondary-button");
                    removeButton.setOnAction(event -> {
                        Product selectedProduct = getTableRow().getItem();
                        if (selectedProduct != null) {
                            saleProducts.remove(selectedProduct);
                            quantities.remove(selectedProduct.id());
                            updateTotalAmount();
                        }
                    });
                }
            }
        });
    }

    private void saveQuantity(TableCell<Product, Integer> cell, TextField quantityField) {
        Product product = cell.getTableRow().getItem();
        if (product == null) {
            return;
        }

        String previousQuantity = String.valueOf(quantities.get(product.id()));

        try {
            int quantity = Integer.parseInt(quantityField.getText().trim());
            if (quantity <= 0) {
                showAlert(Alert.AlertType.ERROR,resources.getString("common.error"), resources.getString("cashRegister.quantityPositive"));
                quantityField.setText(String.valueOf(quantities.get(product.id())));
                return;
            }
            if (!productService.isAvaliableCountForCurrentStock(product, quantity)) {
                quantityField.setText(previousQuantity);
                showAlert(Alert.AlertType.ERROR, "Insufficient stock",
                        "Only " + product.currentStock() + " units are available.");
                return;
            }
            quantities.put(product.id(), quantity);
            saleItemsTable.refresh();
            updateTotalAmount();
        } catch (NumberFormatException e) {
            quantityField.setText(previousQuantity);
        } catch (IllegalArgumentException e) {
            quantityField.setText(previousQuantity);
            showAlert(Alert.AlertType.ERROR, resources.getString("common.error"), resources.getString("cashRegister.enterQuantity"));
        }
    }

    private void showAlert(Alert.AlertType type, String header, String message) {
        Alert alert = UIComponentConfigurator.createAlert(type);
        alert.setTitle("PerfumeStore");
        alert.setHeaderText(header);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void updateTotalAmount() {
        BigDecimal total = BigDecimal.ZERO;

        for (Product product : saleProducts) {
            int quantity = quantities.getOrDefault(product.id(), 1);

            total = total.add(product.price().multiply(BigDecimal.valueOf(quantity)));
        }

        totalAmountLabel.setText(String.format("%.2f €", total));
    }
}
