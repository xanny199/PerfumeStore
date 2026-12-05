package sk.upjs.perfumestore.supply;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcStockSupplyDAOTest {

    private static final LocalDate START = LocalDate.of(2026, 1, 10);
    private static final LocalDate END = LocalDate.of(2026, 1, 20);

    private JdbcTemplate jdbcTemplate;
    private StockSupplyDAO stockSupplyDAO;
    private JdbcTransactionManager jdbcTransactionManager;
    private TransactionStatus transaction;

    @BeforeEach
    void setUp() {
        jdbcTemplate = TestFactory.INSTANCE.getJdbcTemplate();
        stockSupplyDAO = new JdbcStockSupplyDAO(jdbcTemplate);
        jdbcTransactionManager = new JdbcTransactionManager(jdbcTemplate.getDataSource());
        transaction = jdbcTransactionManager.getTransaction(new DefaultTransactionDefinition());
    }

    @AfterEach
    void tearDown() {
        if (transaction != null) {
            jdbcTransactionManager.rollback(transaction);
        }
    }

    @Test
    void testSave() {
        Long productId = addProduct();
        StockSupply supply = newSupply(productId, START, "7.50");

        StockSupply saved = stockSupplyDAO.save(supply);

        assertNotNull(saved.id());
        assertEquals(supply.withId(saved.id()), saved);

        StockSupply stored = jdbcTemplate.queryForObject("""
                SELECT id, product_id, supplier_name, quantity_added, supply_date, purchase_price
                FROM stock_supply
                WHERE id = ?
                """, new DataClassRowMapper<>(StockSupply.class), saved.id());
        assertEquals(saved, stored);
    }

    @Test
    void testSaveWithNullSupply() {
        assertThrows(NullPointerException.class, () -> stockSupplyDAO.save(null));
    }

    @Test
    void testSaveWithId() {
        StockSupply supply = newSupply(addProduct(), START, "7.50").withId(1L);

        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.save(supply));
    }

    @Test
    void testSaveWithInvalidQuantity() {
        StockSupply supply = newSupply(addProduct(), START, "7.50");

        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.save(supply.withQuantityAdded(0)));
        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.save(supply.withQuantityAdded(-1)));
    }

    @Test
    void testFindAll() {
        Long firstProduct = addProduct();
        Long secondProduct = addProduct();

        StockSupply older = addSupply(firstProduct, START, "7.50");
        StockSupply expensive = addSupply(secondProduct, END, "9.00");
        StockSupply cheaper = addSupply(firstProduct, END, "5.00");

        List<StockSupply> all = stockSupplyDAO.findAll();

        assertEquals(List.of(cheaper, expensive, older), all);
    }

    @Test
    void testFindByProductId() {
        Long productId = addProduct();
        StockSupply older = addSupply(productId, START, "7.50");
        StockSupply first = addSupply(productId, END, "7.00");
        StockSupply second = addSupply(productId, END, "9.00");
        addSupply(addProduct(), END, "8.00");

        assertEquals(List.of(second, first, older), stockSupplyDAO.findByProductId(productId));
    }

    @Test
    void testFindByProductIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.findByProductId(null));
        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.findByProductId(0L));
        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.findByProductId(-1L));
    }

    @Test
    void testFindByProductIdAndDateRange() {
        Long productId = addProduct();
        StockSupply atStart = addSupply(productId, START, "8.00");
        StockSupply atEnd = addSupply(productId, END, "9.00");
        StockSupply cheaperAtEnd = addSupply(productId, END, "5.00");

        addSupply(productId, START.minusDays(1), "8.00");
        addSupply(productId, END.plusDays(1), "9.00");
        addSupply(addProduct(), START, "10.00");

        assertEquals(List.of(cheaperAtEnd, atEnd, atStart), stockSupplyDAO.findByProductIdAndDateRange(productId, START, END));
    }

    @Test
    void testFindByProductIdAndDateRangeWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.findByProductIdAndDateRange(null, START, END));
        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.findByProductIdAndDateRange(0L, null, END));
        assertThrows(IllegalArgumentException.class, () -> stockSupplyDAO.findByProductIdAndDateRange(-1L, END, null));
    }

    @Test
    void testFindByDateRange() {
        Long fisrtProduct = addProduct();
        Long secondProduct = addProduct();

        StockSupply atStart = addSupply(fisrtProduct, START, "8.00");
        StockSupply atEnd = addSupply(secondProduct, END, "9.00");
        StockSupply cheaperAtEnd = addSupply(fisrtProduct, END, "5.00");
        addSupply(fisrtProduct, START.minusDays(1), "8.00");
        addSupply(fisrtProduct, END.plusDays(1), "9.00");

        List<StockSupply> allByDateRange = stockSupplyDAO.findByDateRange(START, END);

        assertEquals(List.of(cheaperAtEnd, atEnd, atStart), allByDateRange);
    }

    @Test
    void testDeleteById() {
        Long productId = addProduct();
        StockSupply supply = addSupply(productId, START, "8.00");
        StockSupply other = addSupply(productId, END, "9.00");

        assertTrue(stockSupplyDAO.deleteById(supply.id()));
        assertEquals(List.of(other), stockSupplyDAO.findByProductId(productId));
    }

    @Test
    void testDeleteByIdWithMissingId() {
        assertFalse(stockSupplyDAO.deleteById(Long.MAX_VALUE));
    }

    private Long addProduct() {
        return jdbcTemplate.queryForObject("""
                INSERT INTO product (name, brand, category_type, volume_ml, price, release_year)
                VALUES (?, ?, CAST(? AS category_type), ?, ?, ?)
                RETURNING id
                """, Long.class, "Test Product", "Test Brand", "PARFUM", 50, new BigDecimal("25.00"), 2025);
    }

    private StockSupply addSupply(Long productId, LocalDate date, String price) {
        StockSupply supply = newSupply(productId, date, price);
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO stock_supply (product_id, supplier_name, quantity_added, supply_date, purchase_price)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """, Long.class, supply.productId(), supply.supplierName(),
                supply.quantityAdded(), supply.supplyDate(), supply.purchasePrice());
        return supply.withId(id);
    }

    private StockSupply newSupply(Long productId, LocalDate date, String price) {
        return new StockSupply(null, productId, "Test Supplier", 5, date, new BigDecimal(price));
    }
}