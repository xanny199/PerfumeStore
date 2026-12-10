package sk.upjs.perfumestore.controller.ProductCatalogControllers;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.FlowPane;
import sk.upjs.perfumestore.config.SceneManager;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductService;
import sk.upjs.perfumestore.user.UserAccount;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Comparator;
import java.util.ResourceBundle;
import java.util.stream.Stream;

public class ProductCatalogController {
    @FXML
    private ResourceBundle resources;

    @FXML
    private ComboBox<Product.TargetAudience> audienceComboBox;

    @FXML
    private ComboBox<String> brandComboBox;

    @FXML
    private ComboBox<Product.CategoryType> categoryComboBox;

    @FXML
    private Label productCountLabel;

    @FXML
    private FlowPane productFlowPane;

    @FXML
    private TextField searchField;

    @FXML
    private ComboBox<String> sortComboBox;

    private final ProductService productService;

    private final SceneManager sceneManager;

    private final UserAccount currentUserAccount;

    public ProductCatalogController(ProductService productService, SceneManager sceneManager, UserAccount currentUserAccount) {
        this.productService = productService;
        this.sceneManager = sceneManager;
        this.currentUserAccount = currentUserAccount;
    }

    private List<Product> availableProducts;

    @FXML
    private void initialize() {
        availableProducts = productService.getAllAvailableProducts();

        productCountLabel.setText(availableProducts.size() + " " +resources.getString("productsLabel"));

        initializeComboBoxes();
        setupFilterListeners();

        displayProducts(availableProducts);
    }

    private void displayProducts(List<Product> products) {
        productFlowPane.getChildren().clear();

        String fxmlPath = "/sk/upjs/perfumestore/fxml/dialogs/product-card.fxml";
        for (Product p : products) {
            var loaderForProductCard = sceneManager.loadProductCatalogCard(fxmlPath);

            try {
                Parent productCard = loaderForProductCard.load();

                ProductCardController controller = loaderForProductCard.getController();
                controller.setProduct(p);
                controller.setCurrentUserAccount(currentUserAccount);


                productFlowPane.getChildren().add(productCard);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load product card: " + p.id(), e);
            }
        }
    }

    @FXML
    void resetFiltersOnAction(ActionEvent event) {
        searchField.clear();

        categoryComboBox.setValue(null);
        brandComboBox.setValue(null);
        audienceComboBox.setValue(null);
        sortComboBox.setValue(null);
    }

    private void initializeComboBoxes() {
        categoryComboBox.setItems(FXCollections.observableArrayList(Product.CategoryType.values()));
        audienceComboBox.setItems(FXCollections.observableArrayList(Product.TargetAudience.values()));

        brandComboBox.setItems(FXCollections.observableArrayList(
                availableProducts.stream()
                        .map(Product::brand)
                        .filter(Objects::nonNull)
                        .distinct()
                        .sorted()
                        .toList()
                )
        );

        sortComboBox.setItems(FXCollections.observableArrayList(
                "sort.nameAsc",
                "sort.nameDesc",
                "sort.priceAsc",
                "sort.priceDesc"
        ));

        UIComponentConfigurator.setupCombox(categoryComboBox, category -> resources.getString("category." + category.name()));
        UIComponentConfigurator.setupCombox(audienceComboBox, audience -> resources.getString("audience." + audience.name()));
        UIComponentConfigurator.setupCombox(brandComboBox, brand -> brand);
        UIComponentConfigurator.setupCombox(sortComboBox, key -> resources.getString(key));
    }


    private void applyFilters() {
        String search = searchField.getText().trim().toLowerCase();

        Product.CategoryType selectedCategory = categoryComboBox.getValue();

        String selectedBrand = brandComboBox.getValue();

        Product.TargetAudience selectedAudience = audienceComboBox.getValue();

        String selectedSort = sortComboBox.getValue();

        Stream<Product> stream = availableProducts.stream();

        if (!search.isEmpty()) {
            stream = stream.filter(product ->
                    product.name().toLowerCase().contains(search)
                            || product.brand().toLowerCase().contains(search)
            );
        }

        if (selectedCategory != null) {
            stream = stream.filter(product -> product.categoryType() == selectedCategory);
        }

        if (selectedBrand != null && !selectedBrand.equals("Brand")) {
            stream = stream.filter(product ->
                    product.brand().equals(selectedBrand)
            );
        }

        if (selectedAudience != null) {
            stream = stream.filter(product -> product.targetAudience() == selectedAudience);
        }

        if (selectedSort != null) {
            switch (selectedSort) {
                case "sort.nameAsc" ->
                        stream = stream.sorted(
                                Comparator.comparing(Product::name)
                        );

                case "sort.nameDesc" ->
                        stream = stream.sorted(
                                Comparator.comparing(Product::name).reversed()
                        );

                case "sort.priceAsc" ->
                        stream = stream.sorted(
                                Comparator.comparing(Product::price)
                        );

                case "sort.priceDesc" ->
                        stream = stream.sorted(
                                Comparator.comparing(Product::price).reversed()
                        );
            }
        }

        List<Product> filteredProducts = stream.toList();

        productCountLabel.setText(filteredProducts.size() + " " + resources.getString("productsLabel"));
        displayProducts(filteredProducts);
    }


    private void setupFilterListeners() {
        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        categoryComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        brandComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        audienceComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );

        sortComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
    }
}
