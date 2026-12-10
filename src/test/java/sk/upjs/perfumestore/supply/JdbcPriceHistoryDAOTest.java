package sk.upjs.perfumestore.supply;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JdbcPriceHistoryDAOTest {

    private static final OffsetDateTime START = OffsetDateTime.parse("2026-01-10T10:00:00Z");
    private static final OffsetDateTime END = START.plusDays(2);
    private static final BigDecimal OLD_PRICE = new BigDecimal("10.00");
    private static final BigDecimal NEW_PRICE = new BigDecimal("12.50");

    private static final List<Long> badIds = Arrays.asList(null, 0L, -1L);

    private JdbcTemplate jdbcTemplate;
    private PriceHistoryDAO priceHistoryDAO;
    private JdbcTransactionManager transactionManager;
    private TransactionStatus transaction;

    @BeforeEach
    void setUp() {
        jdbcTemplate = TestFactory.INSTANCE.getJdbcTemplate();
        priceHistoryDAO = new JdbcPriceHistoryDAO(jdbcTemplate);
        transactionManager = new JdbcTransactionManager(jdbcTemplate.getDataSource());
        transaction = transactionManager.getTransaction(new DefaultTransactionDefinition());
    }

    @AfterEach
    void tearDown() {
        if (transaction != null) {
            transactionManager.rollback(transaction);
        }
    }

    @Test
    void testSave() {
        Long productId = addProduct();
        PriceHistory change = new PriceHistory(null, productId, OLD_PRICE, NEW_PRICE, START);

        PriceHistory saved = priceHistoryDAO.save(change);

        assertNotNull(saved.id());
        assertEquals(change.withId(saved.id()), saved);
    }

    @Test
    void testSaveWithNullHistory() {
        assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.save(null));
    }

    @Test
    void testSaveWithId() {
        PriceHistory change = new PriceHistory(1L, 1L, OLD_PRICE, NEW_PRICE, START);

        assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.save(change));
    }

    @Test
    void testSaveWithInvalidNewPrice() {
        PriceHistory change = new PriceHistory(null, addProduct(), OLD_PRICE, NEW_PRICE, START);

        assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.save(change.withNewPrice(BigDecimal.ZERO)));
        assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.save(change.withNewPrice(new BigDecimal("-0.01"))));
    }

    @Test
    void testSaveWithInvalidOldPrice() {
        PriceHistory change = new PriceHistory(null, addProduct(), OLD_PRICE, NEW_PRICE, START);

        assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.save(change.withOldPrice(BigDecimal.ZERO)));
        assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.save(change.withOldPrice(new BigDecimal("-0.01"))));
    }

    @Test
    void testFindAll() {
        PriceHistory older = addHistory(addProduct(), START);
        PriceHistory newer = addHistory(addProduct(), END);

        assertEquals(List.of(newer, older), priceHistoryDAO.findAll());
    }

    @Test
    void testFindProductPriceChanges() {
        Long productId = addProduct();
        var later = START.plusDays(1);
        addHistory(productId, START.minusSeconds(1));
        addHistory(productId, START);
        addHistory(productId, later);
        addHistory(productId, END);

        var changes = priceHistoryDAO.findProductPriceChanges(START, END);

        assertEquals(List.of(
                new ProductPriceChange("Test Product", "Test Brand", 50, OLD_PRICE, NEW_PRICE, later),
                new ProductPriceChange("Test Product", "Test Brand", 50, OLD_PRICE, NEW_PRICE, START)
        ), changes);
    }

    @Test
    void testFindByProductId() {
        Long productId = addProduct();
        PriceHistory older = addHistory(productId, START);
        PriceHistory newer = addHistory(productId, END);

        assertEquals(List.of(newer, older), priceHistoryDAO.findByProductId(productId));
    }

    @Test
    void testFindByProductIdWithInvalidId() {
        for (Long id : badIds) {
            assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.findByProductId(id));
        }
    }

    @Test
    void testFindByProductIdAndDateRange() {
        Long productId = addProduct();
        PriceHistory atStart = addHistory(productId, START);
        PriceHistory atEnd = addHistory(productId, END);
        addHistory(productId, START.minusSeconds(1));
        addHistory(productId, END.plusSeconds(1));
        addHistory(addProduct(), START.plusDays(1));

        assertEquals(List.of(atEnd, atStart), priceHistoryDAO.findByProductIdAndDateRange(productId, START, END));
    }

    @Test
    void testFindByProductIdAndDateRangeWithInvalidId() {
        for (Long id : badIds) {
            assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.findByProductIdAndDateRange(id, START, END));
        }
    }

    @Test
    void testFindByDateRange() {
        Long firstProductId = addProduct();
        Long secondProductId = addProduct();
        PriceHistory first = addHistory(firstProductId, START);
        PriceHistory second = addHistory(secondProductId, END);
        addHistory(firstProductId, START.minusSeconds(1));
        addHistory(firstProductId, END.plusSeconds(1));

        assertEquals(List.of(second, first), priceHistoryDAO.findByDateRange(START, END));
    }

    @Test
    void testDeleteById() {
        Long productId = addProduct();
        PriceHistory change = addHistory(productId, START);
        PriceHistory other = addHistory(productId, END);

        assertTrue(priceHistoryDAO.deleteById(change.id()));
        assertEquals(List.of(other), priceHistoryDAO.findByProductId(productId));
    }

    @Test
    void testDeleteByIdWithInvalidId() {
        for (Long id : badIds) {
            assertThrows(IllegalArgumentException.class, () -> priceHistoryDAO.deleteById(id));
        }
    }

    @Test
    void testDeleteByIdWithMissingHistory() {
        assertFalse(priceHistoryDAO.deleteById(Long.MAX_VALUE));
    }

    private Long addProduct() {
        return jdbcTemplate.queryForObject("""
                INSERT INTO product (name, brand, category_type, volume_ml, price, release_year)
                VALUES (?, ?, CAST(? AS category_type), ?, ?, ?)
                RETURNING id
                """, Long.class, "Test Product", "Test Brand", "PARFUM", 50, OLD_PRICE, 2025);
    }

    private PriceHistory addHistory(Long productId, OffsetDateTime changedAt) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO price_history (product_id, old_price, new_price, changed_at)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """, Long.class, productId, OLD_PRICE, NEW_PRICE, changedAt);
        return new PriceHistory(id, productId, OLD_PRICE, NEW_PRICE, changedAt);
    }
}