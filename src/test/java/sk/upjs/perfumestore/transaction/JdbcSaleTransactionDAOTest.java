package sk.upjs.perfumestore.transaction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import sk.upjs.perfumestore.TestFactory;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static sk.upjs.perfumestore.transaction.SaleTransaction.OrderStatus.*;
import static sk.upjs.perfumestore.transaction.SaleTransaction.TransactionType.*;

class JdbcSaleTransactionDAOTest {
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-01-10T00:00Z");
    private static final OffsetDateTime END = START.plusDays(1);
    private static final BigDecimal PRICE = new BigDecimal("12.50");

    private JdbcTemplate jdbc;
    private JdbcTransactionManager manager;
    private TransactionStatus transaction;
    private SaleTransactionDAO dao;
    private Long customer;
    private Long employee;
    private Long product;

    @BeforeEach
    void setUp() {
        jdbc = TestFactory.INSTANCE.getJdbcTemplate();
        manager = new JdbcTransactionManager(jdbc.getDataSource());
        transaction = manager.getTransaction(null);
        dao = new JdbcSaleTransactionDAO(jdbc);
        customer = addUser("CLIENT");
        employee = addUser("CASHIER");
        product = addProduct();
    }

    @AfterEach
    void rollBack() {
        if (transaction != null) {
            manager.rollback(transaction);
        }
    }

    @Test
    void testSave() {
        Long secondProduct = addProduct();
        var draft = order(2).withItems(List.of(item(product, 2), item(secondProduct, 1)))
                .withTotalPrice(new BigDecimal("37.50"));

        SaleTransaction saved = dao.save(draft);
        SaleTransaction found = dao.findById(saved.id());

        assertNotNull(saved.createdAt());
        assertEquals(saved.withItems(found.items()), found);
        assertEquals(2, found.items().size());
        assertTrue(found.items().stream().allMatch(item -> saved.id().equals(item.transactionId()) && item.id() != null));
        assertEquals(List.of(draft.items().get(0), draft.items().get(1)), found.items().stream()
                .sorted(java.util.Comparator.comparing(TransactionItem::productId))
                .map(item -> item.withId(null).withTransactionId(null))
                .toList());
        assertEquals(3, readStock(product));
        assertEquals(4, readStock(secondProduct));
    }

    @Test
    void testSaveWithInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> dao.save(null));
        assertThrows(IllegalArgumentException.class, () -> dao.save(order(1).withId(1L)));
        assertThrows(IllegalArgumentException.class, () -> dao.save(order(1).withItems(null)));
        assertThrows(IllegalArgumentException.class, () -> dao.save(order(1).withItems(List.of())));
        assertTrue(dao.findByCustomerId(customer).isEmpty());
    }

    @Test
    void testSaveWithoutStock() {
        assertThrows(IllegalArgumentException.class, () -> dao.save(order(6)));
        assertEquals(5, readStock(product));
    }

    @Test
    void testFindAll() {
        Long older = addOrder(customer, null, ONLINE_ORDER, PENDING, START);
        Long newer = addOrder(null, employee, IN_STORE_SALE, COMPLETED, START.plusHours(1));

        assertEquals(List.of(newer, older), ids(dao.findAll()));
    }

    @Test
    void testFindById() {
        Long id = addOrder(customer, null, ONLINE_ORDER, PENDING, START);

        SaleTransaction found = dao.findById(id);
        assertEquals(id, found.id());
        assertEquals(customer, found.customerId());
        assertEquals(PENDING, found.status());
        assertTrue(found.items().isEmpty());
        assertNull(dao.findById(Long.MAX_VALUE));
        assertThrows(IllegalArgumentException.class, () -> dao.findById(null));
        assertThrows(IllegalArgumentException.class, () -> dao.findById(0L));
    }

    @Test
    void testFindByCustomerId() {
        Long id = addOrder(customer, null, ONLINE_ORDER, PENDING, START);
        addOrder(addUser("CLIENT"), null, ONLINE_ORDER, PENDING, START);

        assertEquals(List.of(id), ids(dao.findByCustomerId(customer)));
        assertThrows(IllegalArgumentException.class, () -> dao.findByCustomerId(null));
        assertThrows(IllegalArgumentException.class, () -> dao.findByCustomerId(0L));
    }

    @Test
    void testFindByEmployeeId() {
        Long id = addOrder(null, employee, IN_STORE_SALE, COMPLETED, START);
        addOrder(null, addUser("CASHIER"), IN_STORE_SALE, COMPLETED, START);

        assertEquals(List.of(id), ids(dao.findByEmployeeId(employee)));
        assertThrows(IllegalArgumentException.class, () -> dao.findByEmployeeId(null));
        assertThrows(IllegalArgumentException.class, () -> dao.findByEmployeeId(0L));
    }

    @Test
    void testFindByStatus() {
        Long pending = addOrder(customer, null, ONLINE_ORDER, PENDING, START);
        Long completed = addOrder(customer, null, ONLINE_ORDER, COMPLETED, START);

        var matches = ids(dao.findByStatus(PENDING));
        assertTrue(matches.contains(pending));
        assertFalse(matches.contains(completed));
        assertThrows(IllegalArgumentException.class, () -> dao.findByStatus(null));
    }

    @Test
    void testFindSaleTransactionsByDateRange() {
        Long first = addOrder(customer, null, ONLINE_ORDER, COMPLETED, START);
        Long last = addOrder(null, employee, IN_STORE_SALE, COMPLETED, END.minusSeconds(1));
        Long before = addOrder(null, employee, IN_STORE_SALE, COMPLETED, START.minusSeconds(1));
        Long end = addOrder(null, employee, IN_STORE_SALE, COMPLETED, END);
        Long pending = addOrder(customer, null, ONLINE_ORDER, PENDING, START);

        var fixtureIds = List.of(first, last, before, end, pending);
        assertEquals(List.of(last, first), ids(dao.findSaleTransactionsByDateRange(START, END)).stream()
                .filter(fixtureIds::contains).toList());
    }

    @Test
    void testFindProductSalesStatsByDate() {
        addItem(addOrder(customer, null, ONLINE_ORDER, COMPLETED, START), 2);
        addItem(addOrder(null, employee, IN_STORE_SALE, COMPLETED, END.minusSeconds(1)), 3);
        addItem(addOrder(null, employee, IN_STORE_SALE, COMPLETED, START.minusSeconds(1)), 7);
        addItem(addOrder(customer, null, ONLINE_ORDER, PENDING, START), 8);
        addItem(addOrder(null, employee, IN_STORE_SALE, COMPLETED, END), 9);

        var actual = dao.findProductSalesStatsByDate(START, END).stream()
                .filter(stat -> product.equals(stat.productId())).toList();

        assertEquals(List.of(new ProductSalesStat(product, "Perfume", "Brand", 50, 5,
                new BigDecimal("62.50"))), actual);
    }

    @Test
    void testChangeStatus() {
        Long id = dao.save(order(2)).id();

        assertTrue(dao.changeStatus(id, COMPLETED));
        assertEquals(COMPLETED, dao.findById(id).status());
        assertEquals(3, readStock(product));
        assertFalse(dao.changeStatus(id, CANCELLED));
        assertEquals(3, readStock(product));
    }

    @Test
    void testChangeStatusToCancelled() {
        Long id = dao.save(order(2)).id();

        assertTrue(dao.changeStatus(id, CANCELLED));
        assertEquals(CANCELLED, dao.findById(id).status());
        assertEquals(5, readStock(product));
    }

    @Test
    void testChangeStatusWithInvalidInput() {
        Long id = addOrder(customer, null, ONLINE_ORDER, PENDING, START);

        assertThrows(IllegalArgumentException.class, () -> dao.changeStatus(null, COMPLETED));
        assertThrows(IllegalArgumentException.class, () -> dao.changeStatus(0L, COMPLETED));
        assertThrows(IllegalArgumentException.class, () -> dao.changeStatus(id, null));
        assertFalse(dao.changeStatus(id, PENDING));
        assertFalse(dao.changeStatus(Long.MAX_VALUE, CANCELLED));
        assertEquals(PENDING, dao.findById(id).status());
    }

    private SaleTransaction order(int quantity) {
        return new SaleTransaction(null, customer, null, ONLINE_ORDER, null, null, PENDING,
                PRICE.multiply(BigDecimal.valueOf(quantity)), List.of(item(product, quantity)));
    }

    private TransactionItem item(Long productId, int quantity) {
        return new TransactionItem(null, null, productId, quantity, PRICE);
    }

    private List<Long> ids(List<SaleTransaction> transactions) {
        return transactions.stream().map(SaleTransaction::id).toList();
    }

    private Long addUser(String role) {
        return jdbc.queryForObject("""
                INSERT INTO user_account (email, password_hash, first_name, last_name, role)
                VALUES (?, ?, ?, ?, CAST(? AS user_role))
                RETURNING id
                """, Long.class, UUID.randomUUID() + "@example.com", "test-hash", "Anna", "Test", role);
    }

    private Long addProduct() {
        return jdbc.queryForObject("""
                INSERT INTO product (name, brand, category_type, volume_ml, price, release_year, current_stock)
                VALUES (?, ?, CAST(? AS category_type), ?, ?, ?, ?)
                RETURNING id
                """, Long.class, "Perfume", "Brand", "PARFUM", 50, PRICE, 2025, 5);
    }

    private Long addOrder(Long customerId, Long employeeId, SaleTransaction.TransactionType type,
                          SaleTransaction.OrderStatus status, OffsetDateTime date) {
        return jdbc.queryForObject("""
                INSERT INTO sale_transaction (customer_id, employee_id, transaction_type, status, created_at, total_price)
                VALUES (?, ?, CAST(? AS transaction_type), CAST(? AS order_status), ?, ?)
                RETURNING id
                """, Long.class, customerId, employeeId, type.name(), status.name(), date, PRICE);
    }

    private void addItem(Long transactionId, int quantity) {
        jdbc.update("""
                INSERT INTO transaction_item (transaction_id, product_id, quantity, unit_price)
                VALUES (?, ?, ?, ?)
                """, transactionId, product, quantity, PRICE);
    }

    private Integer readStock(Long productId) {
        return jdbc.queryForObject("SELECT current_stock FROM product WHERE id = ?", Integer.class, productId);
    }
}