package sk.upjs.perfumestore.controller.EmployeeManagementControllers;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import sk.upjs.perfumestore.config.SceneManager;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.user.UserAccount;
import sk.upjs.perfumestore.user.UserAccountService;

import java.io.IOException;
import java.util.stream.Stream;
import java.util.ResourceBundle;
import java.text.MessageFormat;

public class EmployeeManagementController {

    @FXML
    private ResourceBundle resources;

    @FXML
    private TextField employeeSearchField;

    @FXML
    private TableView<UserAccount> employeesTable;

    @FXML
    private TableColumn<UserAccount, String> nameColumn;

    @FXML
    private TableColumn<UserAccount, String> emailColumn;

    @FXML
    private TableColumn<UserAccount, String> phoneColumn;

    @FXML
    private TableColumn<UserAccount, String> statusColumn;

    @FXML
    private TableColumn<UserAccount, Void> actionColumn;


    private final ObservableList<UserAccount> allEmployees =
            FXCollections.observableArrayList();

    private final ObservableList<UserAccount> filteredEmployees =
            FXCollections.observableArrayList();

    private final UserAccountService userAccountService;

    private final SceneManager sceneManager;

    private static final double ROW_HEIGHT = 40;
    private static final double HEADER_HEIGHT = 42;

    public EmployeeManagementController(UserAccountService userAccountService, SceneManager sceneManager) {
        this.userAccountService = userAccountService;
        this.sceneManager = sceneManager;
    }

    @FXML
    public void initialize() {
        loadEmployees();
        setupFilterListener();

        employeesTable.setItems(filteredEmployees);

        employeesTable.setFixedCellSize(ROW_HEIGHT);
        employeesTable.maxHeightProperty().bind(
                Bindings.createDoubleBinding(
                        () -> HEADER_HEIGHT + Math.max(1,filteredEmployees.size()) * ROW_HEIGHT,
                        filteredEmployees
                )
        );

        initializeTable();
    }

    private void loadEmployees() {
        allEmployees.setAll(userAccountService.getAllEmloyees());
        applyFilters();
    }

    private void initializeTable() {
        nameColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().firstName() + " " + data.getValue().lastName())
        );

        emailColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().email()));

        phoneColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().phone()));

        statusColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().isActive().toString())
        );
        UIComponentConfigurator.setupStatusColumn(statusColumn, resources);

        setupActionColumn();
    }

    private void applyFilters() {
        String search = employeeSearchField.getText().trim().toLowerCase();

        Stream<UserAccount> stream = allEmployees.stream();

        if (!search.isEmpty()) {
            stream = stream.filter(
                    user -> {
                        String fullName = (user.firstName() + " " + user.lastName()).toLowerCase();
                        return fullName.contains(search);
                    }
            );
        }

        filteredEmployees.setAll(stream.toList());
    }

    private void setupFilterListener() {
        employeeSearchField.textProperty().addListener(
                (observable, oldValue, newValue) -> applyFilters()
        );
    }

    private void setupActionColumn() {
        actionColumn.setCellFactory(column -> new TableCell<>() {

            private final Button button = new Button();

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);

                if (empty) {
                    setGraphic(null);
                    return;
                }

                UserAccount cashier = getTableRow().getItem();
                if (cashier == null) {
                    setGraphic(null);
                    return;
                }

                if (!cashier.isActive()) {
                    button.setText(resources.getString("common.activate"));
                } else {
                    button.setText(resources.getString("common.deactivate"));
                }

                button.getStyleClass().add("secondary-button");
                button.setOnAction(event -> {
                    UserAccount selectedCashier = getTableRow().getItem();
                    if (selectedCashier != null) {
                        boolean confirm = showAlert(resources.getString("employees.changeStatus"), MessageFormat.format(resources.getString("employees.cashier"), cashier.firstName() + " " + cashier.lastName()));
                        if (!confirm) return;
                        userAccountService.changeStatusForEmployer(selectedCashier);
                        loadEmployees();
                    }
                });

                setGraphic(button);
            }
        });
    }

    private boolean showAlert(String header, String message) {
        Alert confirmation = UIComponentConfigurator.createAlert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Perfume Store");
        confirmation.setHeaderText(header);
        confirmation.setContentText(message);

        return confirmation.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    @FXML
    void addCashierButtonOnAction(ActionEvent event) {
        try {
            boolean created = sceneManager.showAddEmployeeDialogs();
            if (created) {
                loadEmployees();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to open Add Cashier dialogs", e);
        }
    }
}
