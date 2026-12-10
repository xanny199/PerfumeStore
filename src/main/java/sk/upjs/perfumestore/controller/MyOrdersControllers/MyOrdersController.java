package sk.upjs.perfumestore.controller.MyOrdersControllers;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.*;
import sk.upjs.perfumestore.config.SceneManager;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.controller.MainLayoutController;
import sk.upjs.perfumestore.controller.OrdersDetailsContorller;
import sk.upjs.perfumestore.exception.NotFoundException;
import sk.upjs.perfumestore.transaction.SaleTransaction;
import sk.upjs.perfumestore.transaction.SaleTransactionService;
import sk.upjs.perfumestore.user.UserAccount;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.ResourceBundle;

public class MyOrdersController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private TableColumn<SaleTransaction, Void> actionColumn;

    @FXML
    private ComboBox<String> allStatusesComboBox;

    @FXML
    private TableColumn<SaleTransaction, Timestamp> dateColumn;

    @FXML
    private TableColumn<SaleTransaction, Long> orderIdColumn;

    @FXML
    private TableView<SaleTransaction> ordersTable;

    @FXML
    private TableColumn<SaleTransaction, SaleTransaction.OrderStatus> statusColumn;

    @FXML
    private TableColumn<SaleTransaction, BigDecimal> totalColumn;


    private UserAccount currentUserAccount;

    private List<SaleTransaction> allOrders = List.of();

    private final ObservableList<SaleTransaction> userOrders =
            FXCollections.observableArrayList();

    private final SaleTransactionService saleTransactionService;
    private final SceneManager sceneManager;
    private final MainLayoutController mainLayoutController;

    private static final double ROW_HEIGHT = 40;
    private static final double HEADER_HEIGHT = 42;

    public MyOrdersController(SaleTransactionService saleTransactionService, SceneManager sceneManager, MainLayoutController mainLayoutController) {
        this.saleTransactionService = saleTransactionService;
        this.sceneManager = sceneManager;
        this.mainLayoutController = mainLayoutController;
    }

    public void setCurrentUserAccount(UserAccount currentUserAccount) {
        this.currentUserAccount = currentUserAccount;

        allOrders = saleTransactionService.getUserOrders(currentUserAccount.id());

        applyFilter();
    }

    @FXML
    private void initialize() {
        ordersTable.setItems(userOrders);
        ordersTable.setPlaceholder(new Label(resources.getString("myOrders.noOrders")));

        initializeStatusCombox();
        setupFilterListeners();

        ordersTable.setFixedCellSize(ROW_HEIGHT);
        ordersTable.maxHeightProperty().bind(
                Bindings.createDoubleBinding(
                        () -> HEADER_HEIGHT + Math.max(1,userOrders.size()) * ROW_HEIGHT,
                        userOrders
                )
        );


        initializeTable();
    }

    private void initializeTable() {
        orderIdColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(data.getValue().id())
        );

        dateColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(data.getValue().createdAt())
        );
        UIComponentConfigurator.setupDateColumn(dateColumn);

        statusColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(data.getValue().status())
        );
        UIComponentConfigurator.setupEnumColumn(statusColumn, resources, "status.");

        totalColumn.setCellValueFactory(data ->
            new ReadOnlyObjectWrapper<>(data.getValue().totalPrice())
        );
        UIComponentConfigurator.setupMoneyColumn(totalColumn);

        setupActionColumn();
    }

    private void initializeStatusCombox() {
        for (SaleTransaction.OrderStatus orderStatus : SaleTransaction.OrderStatus.values()) {
            allStatusesComboBox.getItems().add(orderStatus.name());
        }

        UIComponentConfigurator.setupCombox(allStatusesComboBox, status -> resources.getString("status." + status));
    }

    private void applyFilter() {
        String selectedStatus = allStatusesComboBox.getValue();

        List<SaleTransaction> filteredOrders = allOrders.stream()
                        .filter(order ->
                                selectedStatus == null || order.status().name().equals(selectedStatus)
                        )
                        .toList();

        userOrders.setAll(FXCollections.observableArrayList(filteredOrders));
    }

    @FXML
    void resetStatusComboxOnAction(ActionEvent event) {
        allStatusesComboBox.setValue(null);
    }

    private void setupFilterListeners() {
        allStatusesComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> applyFilter()
        );
    }

    private void setupActionColumn() {
        actionColumn.setCellFactory(column -> new TableCell<>() {
            private final Button detailsButton = new Button(resources.getString("common.details"));

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(detailsButton);

                    detailsButton.getStyleClass().add("secondary-button");
                    detailsButton.setOnAction(event -> {
                        SaleTransaction order = getTableRow().getItem();
                        try {
                            Parent root = sceneManager.showOrderDetails(order, mainLayoutController, OrdersDetailsContorller.PreviousPage.MY_ORDERS);
                            mainLayoutController.showContent(root);
                        } catch (IOException e) {
                            throw new NotFoundException("Error" + e.getMessage());
                        }
                    });
                }
            }
        });
    }
}
