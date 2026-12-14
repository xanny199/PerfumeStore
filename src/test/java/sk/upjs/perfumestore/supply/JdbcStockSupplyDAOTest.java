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

    private Long addProduct() {
        return jdbcTemplate.queryForObject("""
                INSERT INTO product (name, brand, category_type, volume_ml, price, release_year)
                VALUES (?, ?, CAST(? AS category_type), ?, ?, ?)
                RETURNING id
                """, Long.class, "Test Product", "Test Brand", "PARFUM", 50, new BigDecimal("25.00"), 2025);
    }

    private StockSupply newSupply(Long productId, LocalDate date, String price) {
        return new StockSupply(null, productId, "Test Supplier", 5, date, new BigDecimal(price));
    }
}