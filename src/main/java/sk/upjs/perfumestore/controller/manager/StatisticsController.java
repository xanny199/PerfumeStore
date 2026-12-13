package sk.upjs.perfumestore.controller.manager;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import sk.upjs.perfumestore.config.UIComponentConfigurator;
import sk.upjs.perfumestore.product.ProductService;
import sk.upjs.perfumestore.supply.ProductPriceChange;
import sk.upjs.perfumestore.transaction.ProductSalesStat;
import sk.upjs.perfumestore.transaction.SaleTransaction;
import sk.upjs.perfumestore.transaction.SaleTransactionService;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.Period;
import java.util.List;

public class StatisticsController {

    private enum StatsPeriod {
        LAST_7_DAYS("Last 7 days", Period.ofDays(7)),
        LAST_30_DAYS("Last 30 days", Period.ofDays(30)),
        LAST_3_MONTHS("Last 3 months", Period.ofMonths(3)),
        LAST_6_MONTHS("Last 6 months", Period.ofMonths(6)),
        LAST_YEAR("Last year", Period.ofYears(1)),
        ALL_TIME("All time", null);

        private final String label;
        private final Period period;

        StatsPeriod(String label, Period period) {
            this.label = label;
            this.period = period;
        }

        String label() {
            return label;
        }

        OffsetDateTime startFrom(OffsetDateTime now) {
            return period == null ? OffsetDateTime.parse("2000-01-01T00:00:00Z") : now.minus(period);
        }
    }

    @FXML
    private ComboBox<StatsPeriod> periodComboBox;

    @FXML
    private Label totalRevenue;

    @FXML
    private Label completedSalesLabel;

    @FXML
    private TableView<ProductSalesStat> topProductsTable;

    @FXML
    private TableColumn<ProductSalesStat, String> topProductNameColumn;

    @FXML
    private TableColumn<ProductSalesStat, Integer> topProductVolumeColumn;

    @FXML
    private TableColumn<ProductSalesStat, String> topProductBrandColumn;

    @FXML
    private TableColumn<ProductSalesStat, Integer> unitsSoldColumn;

    @FXML
    private TableColumn<ProductSalesStat, BigDecimal> revenueColumn;

    @FXML
    private TableView<ProductPriceChange> priceHistoryTable;

    @FXML
    private TableColumn<ProductPriceChange, String> productNameColumn;

    @FXML
    private TableColumn<ProductPriceChange, Integer> productVolumeColumn;

    @FXML
    private TableColumn<ProductPriceChange, String> productBrandColumn;

    @FXML
    private TableColumn<ProductPriceChange, BigDecimal> oldPriceColumn;

    @FXML
    private TableColumn<ProductPriceChange, BigDecimal> newPriceColumn;

    @FXML
    private TableColumn<ProductPriceChange, OffsetDateTime> dateColumn;

    ObservableList<ProductSalesStat> topProducts = FXCollections.observableArrayList();
    ObservableList<ProductPriceChange> priceHistory = FXCollections.observableArrayList();

    private final SaleTransactionService saleTransactionService;
    private final ProductService productService;


    private static final double ROW_HEIGHT = 40;
    private static final double HEADER_HEIGHT = 42;
    private static final int MAX_VISIBLE_ROWS = 9   ;

    public StatisticsController(SaleTransactionService saleTransactionService, ProductService productService) {
        this.saleTransactionService = saleTransactionService;
        this.productService = productService;
    }

    @FXML
    public void initialize() {

        periodComboBox.setItems(FXCollections.observableArrayList(StatsPeriod.values()));
        UIComponentConfigurator.setupCombox(periodComboBox, StatsPeriod::label);
        periodComboBox.setValue(StatsPeriod.LAST_30_DAYS);

        periodComboBox.valueProperty().addListener((obs, oldValue, newValue) -> reloadAll());

        reloadAll();

        topProductsTable.setItems(topProducts);
        priceHistoryTable.setItems(priceHistory);
        fitTableHeight(priceHistoryTable,priceHistory);
        fitTableHeight(topProductsTable,topProducts);


        initializeTopProductTable();
        initializePriceHistoryTable();
    }

    private void reloadAll() {
        OffsetDateTime end = OffsetDateTime.now();
        OffsetDateTime start = periodComboBox.getValue().startFrom(end);

        topProducts.setAll(saleTransactionService.findAllProductSalesStat(start, end));
        priceHistory.setAll(productService.findAllProductPriceChanges(start, end));
        loadGeneralStatistics(start, end);
    }

    private void loadGeneralStatistics( OffsetDateTime start, OffsetDateTime end) {
        List<SaleTransaction> allCompletedTransaction = saleTransactionService.findAllCompletedTransaction(start, end);

        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalCompletedSales = 0;
        for(SaleTransaction transaction : allCompletedTransaction) {
            totalCompletedSales++;
            totalRevenue = totalRevenue.add(transaction.totalPrice());
        }
        this.totalRevenue.setText(totalRevenue.toString() + "€");
        this.completedSalesLabel.setText(totalCompletedSales+"");
    }

    private void initializeTopProductTable() {
        topProductNameColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().name()));

        topProductVolumeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().volume()));
        UIComponentConfigurator.setupVolumeColumn(topProductVolumeColumn);

        topProductBrandColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().brand()));

        unitsSoldColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().soldQuantity()));

        revenueColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().revenue()));
        UIComponentConfigurator.setupMoneyColumn(revenueColumn);
    }

    private void initializePriceHistoryTable(){
        productNameColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().name()));

        productVolumeColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().volume()));
        UIComponentConfigurator.setupVolumeColumn(productVolumeColumn);

        productBrandColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().brand()));

        oldPriceColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().oldPrice()));
        UIComponentConfigurator.setupMoneyColumn(oldPriceColumn);

        newPriceColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().newPrice()));
        UIComponentConfigurator.setupMoneyColumn(newPriceColumn);

        dateColumn.setCellValueFactory(data ->
                new ReadOnlyObjectWrapper<>(data.getValue().changedAt()));
        UIComponentConfigurator.setupDateColumn(dateColumn);
    }

    private void fitTableHeight(TableView<?> table, ObservableList<?> items) {
        table.setFixedCellSize(ROW_HEIGHT);

        DoubleBinding height = Bindings.createDoubleBinding(
                () -> HEADER_HEIGHT
                        + Math.max(1, Math.min(items.size(), MAX_VISIBLE_ROWS)) * ROW_HEIGHT,
                items
        );

        table.minHeightProperty().bind(height);
        table.prefHeightProperty().bind(height);
        table.maxHeightProperty().bind(height);
    }
}
