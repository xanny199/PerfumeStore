package sk.upjs.perfumestore.config;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Modality;
import javafx.stage.Stage;
import sk.upjs.perfumestore.cart.CartService;
import sk.upjs.perfumestore.controller.cashier.CashRegisterController;
import sk.upjs.perfumestore.controller.cashier.SalesHistoryController;
import sk.upjs.perfumestore.controller.manager.employee.EmployeeEditController;
import sk.upjs.perfumestore.controller.manager.employee.EmployeeManagementController;
import sk.upjs.perfumestore.controller.catalog.ProductCardController;
import sk.upjs.perfumestore.controller.catalog.ProductCatalogController;
import sk.upjs.perfumestore.controller.manager.StatisticsController;
import sk.upjs.perfumestore.controller.order.MyOrdersController;
import sk.upjs.perfumestore.controller.order.OrdersDetailsContorller;
import sk.upjs.perfumestore.controller.manager.product.AddProductController;
import sk.upjs.perfumestore.controller.manager.product.ProductManagmentController;
import sk.upjs.perfumestore.controller.manager.stock.StockManagementController;
import sk.upjs.perfumestore.controller.manager.stock.SupplyEditController;
import sk.upjs.perfumestore.controller.cart.CartController;
import sk.upjs.perfumestore.controller.cart.CartItemController;
import sk.upjs.perfumestore.controller.account.AddressEditController;
import sk.upjs.perfumestore.controller.account.MyAccountController;
import sk.upjs.perfumestore.controller.common.LoginController;
import sk.upjs.perfumestore.controller.common.MainLayoutController;
import sk.upjs.perfumestore.controller.common.RegisterController;
import sk.upjs.perfumestore.controller.cashier.OrderManagementController;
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
import java.util.function.Consumer;

public class SceneManager {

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
        var loaderForLogin = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/common/login.fxml"));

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
        var loaderForMainLayout = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/common/main-layout.fxml"));

        loaderForMainLayout.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(MainLayoutController.class)) {
                return new MainLayoutController(this);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loaderForMainLayout.load();

        MainLayoutController controller = loaderForMainLayout.getController();
        controller.setCurrentUserAccount(user);

        Scene scene = new Scene(root);
        stage.setScene(scene);
        stage.setTitle("Perfume Store");
        stage.centerOnScreen();
    }

    public void showRegister(Stage stage) throws IOException {
        var loaderForRegister = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/common/register.fxml"));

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
        var loader = new FXMLLoader(getClass().getResource(path));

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
        var loaderForMyAccount = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/client/my-account.fxml"));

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
        var loaderForDeliveryAddressAdd = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/address-edit.fxml"));

        loaderForDeliveryAddressAdd.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(AddressEditController.class)){
                return new AddressEditController(deliveryAddressService,userId);
            }throw new IllegalArgumentException("Unknown controller: " + controllerClass.getName());
        });

        Parent root = loaderForDeliveryAddressAdd.load();

        Stage dialogStage = new Stage();
        dialogStage.setTitle("Add Delivery Address");
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();
    }

    public FXMLLoader loadProductCatalogCard(String path) {
        var loader = new FXMLLoader(getClass().getResource(path));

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
        var loader = new FXMLLoader(getClass().getResource(path));

        loader.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(CartItemController.class)) {
                return new CartItemController(cartService);
            }throw new IllegalArgumentException("Unknown controller: " + controllerClass.getName());
        });
        return loader;
    }

    public Parent showOrderDetails(SaleTransaction saleTransaction, MainLayoutController mainLayoutController, OrdersDetailsContorller.PreviousPage previousPage) throws IOException {
        var loaderForOrderDetails = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/order-details.fxml"));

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
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/employee-edit.fxml"));

        loader.setControllerFactory(controllerClass -> {
            if(controllerClass.equals(EmployeeEditController.class)) {
                return new EmployeeEditController(userAccountService);
            } throw new IllegalArgumentException(
                    "Unknown controller: " + controllerClass.getName()
            );
        });

        Parent root = loader.load();

        Stage dialogStage = new Stage();
        dialogStage.setTitle("Add Employee");
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();

        EmployeeEditController controller = loader.getController();
        return controller.isCreated();
    }

    public boolean showAddSupplyDialogs(Product product) throws IOException {
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/supply-edit.fxml"));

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
        dialogStage.setTitle("Add Supply");
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();

        return controller.isCreated();
    }

    public void showAddProductDialogs() throws IOException {
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/perfumestore/fxml/dialogs/product-edit.fxml"));

        loader.setControllerFactory(controllerClass -> {
            if (controllerClass.equals(AddProductController.class)) {
                return new AddProductController(productService);
            }
            throw new IllegalArgumentException("Unknown controller: " + controllerClass.getName());
        });

        Parent root = loader.load();

        Stage dialogStage = new Stage();
        dialogStage.setTitle("Add Product");
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.setScene(new Scene(root));
        dialogStage.centerOnScreen();
        dialogStage.showAndWait();


    }
}
