package sk.upjs.perfumestore.config;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import sk.upjs.perfumestore.cart.CartService;
import sk.upjs.perfumestore.controller.*;
import sk.upjs.perfumestore.controller.CashierControllers.CashRegisterController;
import sk.upjs.perfumestore.controller.EmployeeManagementControllers.EmployeeEditController;
import sk.upjs.perfumestore.controller.EmployeeManagementControllers.EmployeeManagementController;
import sk.upjs.perfumestore.controller.ProductCatalogControllers.ProductCardController;
import sk.upjs.perfumestore.controller.ProductCatalogControllers.ProductCatalogController;
import sk.upjs.perfumestore.controller.MyOrdersControllers.MyOrdersController;
import sk.upjs.perfumestore.controller.OrdersDetailsContorller;
import sk.upjs.perfumestore.controller.ProductManagementControllers.AddProductController;
import sk.upjs.perfumestore.controller.ProductManagementControllers.ProductManagmentController;
import sk.upjs.perfumestore.controller.StockManagementControllers.StockManagementController;
import sk.upjs.perfumestore.controller.StockManagementControllers.SupplyEditController;
import sk.upjs.perfumestore.controller.cartControllers.CartController;
import sk.upjs.perfumestore.controller.cartControllers.CartItemController;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductService;
import sk.upjs.perfumestore.product.productImage.ProductImageService;
import sk.upjs.perfumestore.supply.StockSupplyService;
import sk.upjs.perfumestore.transaction.SaleTransaction;
import sk.upjs.perfumestore.transaction.SaleTransactionService;
import sk.upjs.perfumestore.user.DeliveryAddressService;
import sk.upjs.perfumestore.user.UserAccount;
import sk.upjs.perfumestore.user.UserAccountService;

import java.io.IOException;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.function.Consumer;

public class SceneManager {

    private Locale locale = detectSystemLocale();

    private static Locale detectSystemLocale() {
        return Locale.getDefault().getLanguage().equals("sk") ? Locale.of("sk") : Locale.ENGLISH;
    }

    public ResourceBundle getBundle() {
        return ResourceBundle.getBundle("sk.upjs.perfumestore.i18n.messages", locale);
    }

    public Locale getLocale() {
        return locale;
    }

    public void setLocale(Locale locale) {
        this.locale = locale;
    }

    private final UserAccountService userAccountService;

    private final ProductService productService;

    private final ProductImageService productImageService;

    private final SaleTransactionService saleTransactionService;

    private final DeliveryAddressService deliveryAddressService;

    private final CartService cartService;

    private final StockSupplyService stockSupplyService;

    public SceneManager(UserAccountService userAccountService, ProductService productService, ProductImageService productImageService, DeliveryAddressService deliveryAddressService, SaleTransactionService saleTransactionService, CartService cartService, StockSupplyService stockSupplyService) {
        this.userAccountService = userAccountService;
        this.productService = productService;
        this.productImageService = productImageService;
        this.deliveryAddressService = deliveryAddressService;
        this.saleTransactionService = saleTransactionService;
        this.cartService = cartService;
        this.stockSupplyService = stockSupplyService;
    }

    public void showLogin(Stage stage) throws IOException {
        var loaderForLogin = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/common/login.fxml"),getBundle());

        loaderForLogin.setControllerFactory(controllerClass -> {
            if (controllerClass.equals(LoginController.class)) {
                return new LoginController(userAccountService, this);
            }
            throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loaderForLogin.load();
        Scene scene = new Scene(root);

        stage.setScene(scene);
        stage.setTitle("Perfume Store");
        stage.centerOnScreen();
    }

    public void showMainLayout(Stage stage, UserAccount user) throws IOException {
        showMainLayout(stage, user,null);
    }

    public void showMainLayout(Stage stage, UserAccount user, String startPage) throws IOException {
        var loaderForMainLayout = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/common/main-layout.fxml"),getBundle());

        loaderForMainLayout.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(MainLayoutController.class)) {
                return new MainLayoutController(this);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loaderForMainLayout.load();

        MainLayoutController controller = loaderForMainLayout.getController();
        controller.setCurrentUserAccount(user,startPage);

        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setTitle("Perfume Store");
        stage.centerOnScreen();
    }

    public void showRegister(Stage stage) throws IOException {
        var loaderForRegister = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/common/register.fxml"),getBundle());

        loaderForRegister.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(RegisterController.class)) {
                return new RegisterController(userAccountService, this);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loaderForRegister.load();
        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setTitle("Perfume Store");
        stage.centerOnScreen();
    }

    public Parent showLoadContentPageForMainLayout(String path, UserAccount currentUserAccount, MainLayoutController mainLayoutController) throws IOException {
        var loader = new FXMLLoader(getClass().getResource(path),getBundle());

        loader.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(ProductCatalogController.class)) {
                return new ProductCatalogController(productService, this, currentUserAccount);
            }
            if(controllerClass.equals(MyOrdersController.class)) {
                return new MyOrdersController(saleTransactionService, this, mainLayoutController);
            }
            if (controllerClass.equals(CashRegisterController.class)) {
                return new CashRegisterController(productService, saleTransactionService);
            }
            if (controllerClass.equals(OrderManagementController.class)) {
                return new OrderManagementController(saleTransactionService, userAccountService, this, mainLayoutController);
            }
            if(controllerClass.equals(CartController.class)) {
                return new CartController(cartService, productService, deliveryAddressService, saleTransactionService, this, currentUserAccount);
            }
            if (controllerClass.equals(SalesHistoryController.class)) {
                return new SalesHistoryController(saleTransactionService, this, mainLayoutController);
            }
            if (controllerClass.equals(EmployeeManagementController.class)) {
                return new EmployeeManagementController(userAccountService, this);
            }
            if (controllerClass.equals(StockManagementController.class)) {
                return new StockManagementController(productService, this);
            }
            if (controllerClass.equals(ProductManagmentController.class)) {
                return new ProductManagmentController(productService, this);
            }
            if (controllerClass.equals(StatisticsController.class)) {
                return new StatisticsController(saleTransactionService,productService);
            }
            throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loader.load();

        if (loader.getController() instanceof MyOrdersController controller) {
            controller.setCurrentUserAccount(currentUserAccount);
        }
        if (loader.getController() instanceof CashRegisterController controller) {
            controller.setCurrentUserAccount(currentUserAccount);
        }
        if (loader.getController() instanceof SalesHistoryController controller) {
            controller.setCurrentCashier(currentUserAccount);
        }

        return root;
    }
    public Parent showMyAccountPage(UserAccount user, Consumer<UserAccount> onUserUpdated) throws IOException {
        var loaderForMyAccount = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/client/my-account.fxml"),getBundle());

        loaderForMyAccount.setControllerFactory(controllerClass -> {
            if (controllerClass.equals(MyAccountController.class)) {
                return new MyAccountController(userAccountService, deliveryAddressService,this);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loaderForMyAccount.load();

        MyAccountController controller = loaderForMyAccount.getController();
        controller.setCurrentUserAccount(user);
        controller.setOnUserUpdated(onUserUpdated);

        return root;
    }

    public void showAddAddressDialog(Long userId) throws IOException{
        var loaderForDeliveryAddressAdd = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/address-edit.fxml"),getBundle());

        loaderForDeliveryAddressAdd.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(AddressEditController.class)){
                return new AddressEditController(deliveryAddressService,userId);
            }throw new IllegalArgumentException("Unknown controller: " + controllerClass.getName());
        });

        Parent root = loaderForDeliveryAddressAdd.load();

        Stage dialogStage = new Stage();
        dialogStage.setTitle(getBundle().getString("dialog.addAddress"));
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();
    }

    public FXMLLoader loadProductCatalogCard(String path) {
        var loader = new FXMLLoader(getClass().getResource(path),getBundle());

        loader.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(ProductCardController.class)) {
                return new ProductCardController(productImageService,cartService);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        return loader;
    }

    public FXMLLoader loadCartItem(String path) {
        var loader = new FXMLLoader(getClass().getResource(path),getBundle());

        loader.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(CartItemController.class)) {
                return new CartItemController(cartService);
            }throw new IllegalArgumentException("Unknown controller: " + controllerClass.getName());
        });
        return loader;
    }

    public Parent showOrderDetails(SaleTransaction saleTransaction, MainLayoutController mainLayoutController, OrdersDetailsContorller.PreviousPage previousPage) throws IOException {
        var loaderForOrderDetails = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/order-details.fxml"),getBundle());

        loaderForOrderDetails.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(OrdersDetailsContorller.class)) {
                return new OrdersDetailsContorller(productService);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loaderForOrderDetails.load();

        OrdersDetailsContorller controller = loaderForOrderDetails.getController();
        controller.setCurrentSaleTransaction(saleTransaction);
        controller.setMainLayoutController(mainLayoutController);
        controller.setPreviousPage(previousPage);

        return root;
    }

    public boolean showAddEmployeeDialogs() throws IOException {
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/employee-edit.fxml"),getBundle());

        loader.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(EmployeeEditController.class)) {
                return new EmployeeEditController(userAccountService);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loader.load();

        Stage dialogStage = new Stage();
        dialogStage.setTitle(getBundle().getString("dialog.addEmployee"));
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();

        EmployeeEditController controller = loader.getController();
        return controller.isCreated();
    }

    public boolean showAddSupplyDialogs(Product product) throws IOException {
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/supply-edit.fxml"),getBundle());

        loader.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(SupplyEditController.class)) {
                return new SupplyEditController(stockSupplyService);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loader.load();

        SupplyEditController controller = loader.getController();
        controller.setSelectedProduct(product);

        Stage dialogStage = new Stage();
        dialogStage.setTitle(getBundle().getString("dialog.addSupply"));
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();

        return controller.isCreated();
    }

    public void showAddProductDialogs() throws IOException {
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/product-edit.fxml"),getBundle());

        loader.setControllerFactory(controllerClass -> {
            if (controllerClass.equals(AddProductController.class)) {
                return new AddProductController(productService);
            }
            throw new IllegalArgumentException("Unknown controller: " + controllerClass.getName());
        });

        Parent root = loader.load();

        Stage dialogStage = new Stage();
        dialogStage.setTitle(getBundle().getString("dialog.addProduct"));
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();


    }
}
