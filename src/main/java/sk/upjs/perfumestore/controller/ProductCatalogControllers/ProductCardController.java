package sk.upjs.perfumestore.controller.ProductCatalogControllers;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import org.springframework.dao.DataAccessException;
import sk.upjs.perfumestore.cart.CartService;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.productImage.ProductImageService;
import sk.upjs.perfumestore.user.UserAccount;

import java.net.URL;
import java.util.ResourceBundle;
import java.text.MessageFormat;

public class ProductCardController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private Spinner<Integer> quantitySpinner;

    @FXML
    private Label audienceLabel;

    @FXML
    private Label priceLabel;

    @FXML
    private ImageView productImageView;

    @FXML
    private Label productNameLabel;

    @FXML
    private Label brandLabel;

    @FXML
    private Label volumeLabel;

    @FXML
    private Button detailsButton;

    @FXML
    private VBox detailsBox;

    @FXML
    private Label releaseYearLabel;

    @FXML
    private Label descriptionLabel;

    private Product product;

    private final ProductImageService productImageService;

    private final CartService cartService;

    private UserAccount currentUserAccount;

    public ProductCardController(ProductImageService productImageService, CartService cartService) {
        this.productImageService = productImageService;
        this.cartService = cartService;
    }

    @FXML
    private void initialize() {
        detailsBox.managedProperty().bind(detailsBox.visibleProperty());


        quantitySpinner.getStyleClass().add(Spinner.STYLE_CLASS_SPLIT_ARROWS_HORIZONTAL);

        quantitySpinner.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 99, 1));

        quantitySpinner.getEditor().setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,2}") ? change : null));


        quantitySpinner.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (!isFocused) {
                quantitySpinner.commitValue();
            }
        });
    }

    public void setProduct(Product product) {
        this.product = product;

        productNameLabel.setText(product.name());
        brandLabel.setText(product.brand());
        volumeLabel.setText(product.volumeML() + " ml");
        audienceLabel.setText(product.targetAudience() == null ? "" : resources.getString("audience." + product.targetAudience().name()));
        priceLabel.setText(product.price() + " €");

        releaseYearLabel.setText(MessageFormat.format(resources.getString("card.releaseYear"), String.valueOf(product.releaseYear())));

        descriptionLabel.setText(
                product.description() == null || product.description().isBlank() ? resources.getString("card.noDescription") : product.description()
        );

        productImageService.getProductImageByProductId(product.id())
                .ifPresent(productImage -> {
                    String imagePath = productImage.imagePath();

                    URL imageURL = getClass().getResource(imagePath);

                    if(imageURL != null) {
                        Image image = new Image(String.valueOf(imageURL));
                        productImageView.setImage(image);
                    }
                });
    }

    public void setCurrentUserAccount(UserAccount currentUserAccount) {
        this.currentUserAccount = currentUserAccount;
    }

    @FXML
    void detailsButtonOnAction(ActionEvent event) {
        boolean show = !detailsBox.isVisible();
        detailsBox.setVisible(show);
        detailsButton.setText(resources.getString(show ? "card.hideDetails" : "card.showDetails"));
    }

    @FXML
    void addToCartAction(ActionEvent event) {
        quantitySpinner.commitValue();
        Integer quantity = quantitySpinner.getValue();
        if (quantity == null) {
            quantity = 1;
        }
        try {
            cartService.addToCart(currentUserAccount.id(), product.id(), quantity);
        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.ERROR, resources.getString("card.addFailedHeader"), UIComponentConfigurator.errorText(e, resources));
            return;
        } catch (DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, resources.getString("card.addFailedHeader"), resources.getString("card.addFailed"));
            return;
        }
        quantitySpinner.getValueFactory().setValue(1);
        showAlert(Alert.AlertType.INFORMATION, resources.getString("card.addedHeader"), MessageFormat.format(resources.getString("card.added"), String.valueOf(quantity), product.name()));
    }

    private void showAlert(Alert.AlertType type, String header, String message) {
        var Alert = UIComponentConfigurator.createAlert(type);
        Alert.setTitle("PerfumeStore");
        Alert.setHeaderText(header);
        Alert.setContentText(message);
        Alert.showAndWait();
    }
}
