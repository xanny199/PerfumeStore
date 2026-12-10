package sk.upjs.perfumestore.controller.ProductManagementControllers;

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
import java.math.BigDecimal;
import java.util.List;
import java.util.ResourceBundle;

public class ProductManagmentController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private TextField productSearchField;

    @FXML
    private TableView<Product> productsTable;

    @FXML
    private TableColumn<Product, String> productNameColumn;

    @FXML
    private TableColumn<Product,Integer> volumeColumn;

    @FXML
    private TableColumn<Product,String> brandColumn;

    @FXML
    private TableColumn<Product, Product.CategoryType> categoryColumn;

    @FXML
    private TableColumn<Product, BigDecimal> priceColumn;

    @FXML
    private TableColumn<Product,Integer> stockColumn;

    @FXML
    private TableColumn<Product,Void> actionColumn;

    private final ObservableList<Product> allProducts =
            FXCollections.observableArrayList();
    private final ObservableList<Product> filteredProducts =
            FXCollections.observableArrayList();

    private final ProductService productService;
    private final SceneManager sceneManager;

    private static final double ROW_HEIGHT = 40;
    private static final double HEADER_HEIGHT = 42;


    public ProductManagmentController(ProductService productService, SceneManager sceneManager) {
        this.productService = productService;
        this.sceneManager = sceneManager;
    }

    @FXML
    public void initialize() {
        loadProducts();
        productSearchField.textProperty().addListener(
                (observable, oldValue, newValue) -> applySearch());


        productsTable.setItems(filteredProducts);

        productsTable.setFixedCellSize(ROW_HEIGHT);
        productsTable.maxHeightProperty().bind(
                Bindings.createDoubleBinding(
                        () -> HEADER_HEIGHT + Math.max(1,filteredProducts.size()) * ROW_HEIGHT,
                        filteredProducts
                )
        );
        initializeTable();
    }

    private void initializeTable(){
        productsTable.setFixedCellSize(ROW_HEIGHT);

        productNameColumn.setCellValueFactory(data->
                new ReadOnlyObjectWrapper<>(data.getValue().name()));

        volumeColumn.setCellValueFactory(data->
                new ReadOnlyObjectWrapper<>(data.getValue().volumeML()));
        UIComponentConfigurator.setupVolumeColumn(volumeColumn);

        brandColumn.setCellValueFactory(data->
                new ReadOnlyObjectWrapper<>(data.getValue().brand()));

        categoryColumn.setCellValueFactory(data->
                new ReadOnlyObjectWrapper<>(data.getValue().categoryType()));
        UIComponentConfigurator.setupEnumColumn(categoryColumn, resources, "category.");

        priceColumn.setCellValueFactory(data->
                new ReadOnlyObjectWrapper<>(data.getValue().price()));

        priceColumn.setCellFactory(column -> new TableCell<>(){
            private final TextField priceField = new TextField();
            {
                priceField.setOnAction(event -> commitPrice());
                priceField.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
                    if (!isFocused) {
                        commitPrice();
                    }
                });
            }

            @Override
            protected void updateItem(BigDecimal price,boolean empty){
                super.updateItem(price,empty);
                if(empty ||  price == null){
                    setGraphic(null);
                }else{
                    priceField.setText(price.toPlainString());
                    setGraphic(priceField);
                }
            }

            private void commitPrice(){
                Product product = getTableRow().getItem();
                if(product == null){
                    return;
                }
                try{
                    if(!priceField.getText().trim().matches("\\d+(\\.\\d+)?")){
                        throw new NumberFormatException("Price must be a number");
                    }
                    BigDecimal newPrice = new BigDecimal(priceField.getText().trim().replace(",", "."));
                    if(newPrice.compareTo(product.price()) == 0){
                        return;
                    }
                    productService.changePrice(product.id(), newPrice);
                    loadProducts();
                }catch(NumberFormatException e){
                    priceField.setText(product.price().toString());
                    showAlert(Alert.AlertType.ERROR, resources.getString("productManagement.invalidPriceFormat"), resources.getString("error.priceFormat"));
                }catch (IllegalArgumentException e){
                    priceField.setText(product.price().toString());
                    showAlert(Alert.AlertType.ERROR, resources.getString("productManagement.invalidPrice"), UIComponentConfigurator.errorText(e, resources));
                }
            }


        });

        stockColumn.setCellValueFactory(data->
                new ReadOnlyObjectWrapper<>(data.getValue().currentStock()));

        actionColumn.setCellFactory(column -> new TableCell<>(){
            private final Button removeButton = new Button();

            {
                removeButton.setOnAction(event -> {
                   Product product = getTableRow().getItem();
                   if(product == null){
                       return;
                   }
                   productService.toggleAvailability(product.id());
                   loadProducts();
                });
            }

            @Override
            protected void updateItem(Void item,boolean empty){
                super.updateItem(item,empty);

                Product product =  getTableRow() == null ? null : getTableRow().getItem();
                if(empty || product == null){
                    setGraphic(null);
                    return;
                }
                removeButton.getStyleClass().removeAll("danger-button", "primary-button");
                 if(product.isAvailable()){
                     removeButton.setText(resources.getString("common.deactivate"));
                     removeButton.getStyleClass().add("danger-button");
                 }else{
                     removeButton.setText(resources.getString("common.activate"));
                     removeButton.getStyleClass().add("primary-button");
                 }
                 setGraphic(removeButton);
            }
        });
    }

    private void loadProducts(){
        allProducts.setAll(productService.getAllProducts());
        applySearch();
    }

    private void applySearch(){
        String search = productSearchField.getText().trim().toLowerCase();
        List<Product> filtered = allProducts.stream()
                .filter(product -> search.isEmpty()
                        || product.name().toLowerCase().contains(search)
                        || product.brand().toLowerCase().contains(search))
                .toList();
        filteredProducts.setAll(filtered);

    }

    @FXML
    void addProductAction(ActionEvent event) {
        try{
            sceneManager.showAddProductDialogs();
            loadProducts();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to open Add Product dialogs",e);
        }
    }

    private void showAlert(Alert.AlertType type, String header, String content){
        Alert alert = UIComponentConfigurator.createAlert(type);
        alert.setTitle("PerfumeStore");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
