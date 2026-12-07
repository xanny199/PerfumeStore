package sk.upjs.perfumestore.controller.StockManagementControllers;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import sk.upjs.perfumestore.config.SceneManager;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductService;

import java.io.IOException;
import java.util.stream.Stream;

public class StockManagementController {

    @FXML
    private TextField productSearchField;

    @FXML
    private Button addSupplyButton;

    @FXML
    private TableView<Product> stockTable;

    @FXML
    private TableColumn<Product, String> productColumn;

    @FXML
    private TableColumn<Product, Integer> volumeColumn;

    @FXML
    private TableColumn<Product, String> brandColumn;

    @FXML
    private TableColumn<Product, Integer> currentStockColumn;

    @FXML
    private TableColumn<Product, String> statusColumn;

    @FXML
    private TableColumn<Product, Void> actionColumn;

    private final ObservableList<Product> allProducts =
            FXCollections.observableArrayList();

    private final ObservableList<Product> filteredProducts =
            FXCollections.observableArrayList();

    private final ProductService productService;

    private final SceneManager sceneManager;


    private static final double ROW_HEIGHT = 40;
    private static final double HEADER_HEIGHT = 42;


    public StockManagementController(ProductService productService, SceneManager sceneManager) {
        this.productService = productService;
        this.sceneManager = sceneManager;
    }

    @FXML
    void initialize() {
        loadProducts();
        setupFiltersListeners();

        stockTable.setItems(filteredProducts);

        stockTable.setFixedCellSize(ROW_HEIGHT);
        stockTable.maxHeightProperty().bind(
                Bindings.createDoubleBinding(
                        () -> HEADER_HEIGHT + filteredProducts.size() * ROW_HEIGHT,
                        filteredProducts
                )
        );

        initializeTable();
    }

    private void loadProducts() {
        allProducts.setAll(productService.getAllProducts());
        applyFilters();
    }

    private void applyFilters() {
        String search = productSearchField.getText().trim().toLowerCase();

        Stream<Product> stream = allProducts.stream();

        if (!search.isEmpty()) {
            stream = stream.filter(
                    product -> product.name().toLowerCase().contains(search)
                            || product.brand().toLowerCase().contains(search)
            );
        }

        filteredProducts.setAll(stream.toList());
    }

    private void setupFiltersListeners() {
        productSearchField.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
    }

    private void initializeTable() {
        productColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().name())
        );

        brandColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().brand())
        );

        currentStockColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().currentStock())
        );

        volumeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().volumeML())
        );

        statusColumn.setCellValueFactory(cell -> {
            Product product = cell.getValue();

            if (!product.isAvailable()) {
                return new ReadOnlyObjectWrapper<>("Inactive");
            }

            return new ReadOnlyObjectWrapper<>(
                    product.currentStock() <= 0 ? "Out off stock" : "In stock"
            );
        });

        UIComponentConfigurator.setupStatusStockColumn(statusColumn);

        setupActionColumn();
    }

    private void setupActionColumn() {
        actionColumn.setCellFactory(column -> new TableCell<>() {

            private final Button actionButton = new Button("Add Supply");

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty) {
                    setGraphic(null);
                }

                actionButton.getStyleClass().add("secondary-button");
                actionButton.setOnAction(event -> {
                    Product selectedProduct = getTableRow().getItem();

                    if (selectedProduct != null) {
                        try {
                            boolean create = sceneManager.showAddSupplyDialogs(selectedProduct);
                            if (create) {
                                loadProducts();
                            }
                        } catch (IOException e) {
                            showError("Could not load the supply dialog or refresh the stock table.");
                        }
                    }
                });

                setGraphic(actionButton);
            }
        });
    }

    @FXML
    void addSupplyButtonOnAction(ActionEvent event) {
        try {
            boolean created = sceneManager.showAddSupplyDialogs(null);
            if (created) {
                loadProducts();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to open Add Supply dialogs", e);
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Perfume Store");
        alert.setHeaderText("Stock management");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
