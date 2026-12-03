package sk.upjs.perfumestore.cart;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JdbcCartDAOTest {

    private static final List<Long> INVALID_IDS = Arrays.asList(null, 0L, -1L);
    private static final List<Integer> INVALID_QUANTITIES = Arrays.asList(null, 0, -1);

    private JdbcTemplate jdbcTemplate;
    private CartDAO cartDAO;
    private JdbcTransactionManager transactionManager;
    private TransactionStatus transaction;

    @BeforeEach
    void setUp() {
        jdbcTemplate = TestFactory.INSTANCE.getJdbcTemplate();
        cartDAO = new JdbcCartDAO(jdbcTemplate);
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
    void testFindByUserId() {
        Long userId = addUser("client@example.test");
        Long cartId = addCart(userId);
        CartItem last = addCartItem(cartId, addProduct("Brand B", "Alpha"), 1);
        CartItem second = addCartItem(cartId, addProduct("Brand A", "Beta"), 3);
        CartItem first = addCartItem(cartId, addProduct("Brand A", "Alpha"), 2);
        Long otherCartId = addCart(addUser("other@example.test"));
        addCartItem(otherCartId, first.productId(), 4);

        assertEquals(Optional.of(new Cart(cartId, userId, List.of(first, second, last))),
                cartDAO.findByUserId(userId));
    }

    @Test
    void testFindByUserIdWithEmptyCart() {
        Long userId = addUser("client@example.test");
        Long cartId = addCart(userId);

        assertEquals(Optional.of(new Cart(cartId, userId, List.of())), cartDAO.findByUserId(userId));
    }

    @Test
    void testFindByUserIdWithMissingCart() {
        Long userId = addUser("client@example.test");

        assertTrue(cartDAO.findByUserId(userId).isEmpty());
    }

    @Test
    void testFindByUserIdWithInvalidId() {
        for (Long id : INVALID_IDS) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.findByUserId(id));
        }
    }

    @Test
    void testCreate() {
        Long userId = addUser("client@example.test");

        Cart created = cartDAO.create(userId);

        assertNotNull(created.id());
        assertEquals(userId, created.userId());
        assertTrue(created.items().isEmpty());
        assertEquals(created.id(), jdbcTemplate.queryForObject(
                "SELECT id FROM cart WHERE user_id = ?", Long.class, userId));
    }

    @Test
    void testCreateWithInvalidId() {
        for (Long id : INVALID_IDS) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.create(id));
        }
    }

    @Test
    void testAddItem() {
        Long cartId = addCart(addUser("client@example.test"));
        Long productId = addProduct("Test Brand", "Test Product");

        cartDAO.addItem(cartId, productId, 2);

        List<CartItem> items = findItems(cartId);
        assertEquals(1, items.size());

        CartItem item = items.getFirst();
        assertNotNull(item.id());
        assertEquals(new CartItem(item.id(), cartId, productId, 2), item);
    }

    @Test
    void testAddItemWithExistingProduct() {
        Long cartId = addCart(addUser("client@example.test"));
        Long productId = addProduct("Test Brand", "Test Product");
        CartItem item = addCartItem(cartId, productId, 2);

        cartDAO.addItem(cartId, productId, 3);

        assertEquals(List.of(new CartItem(item.id(), cartId, productId, 5)), findItems(cartId));
    }

    @Test
    void testAddItemWithInvalidArguments() {
        for (Long id : INVALID_IDS) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.addItem(id, 1L, 1));
            assertThrows(IllegalArgumentException.class, () -> cartDAO.addItem(1L, id, 1));
        }
        for (Integer quantity : INVALID_QUANTITIES) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.addItem(1L, 1L, quantity));
        }
    }

    @Test
    void testUpdateQuantity() {
        Long cartId = addCart(addUser("client@example.test"));
        Long otherCartId = addCart(addUser("other@example.test"));
        Long productId = addProduct("Test Brand", "First Product");
        CartItem item = addCartItem(cartId, productId, 2);
        CartItem otherProduct = addCartItem(cartId, addProduct("Test Brand", "Second Product"), 3);
        CartItem otherCartItem = addCartItem(otherCartId, productId, 4);

        cartDAO.updateQuantity(cartId, productId, 6);

        assertEquals(List.of(new CartItem(item.id(), cartId, productId, 6), otherProduct), findItems(cartId));
        assertEquals(List.of(otherCartItem), findItems(otherCartId));
    }

    @Test
    void testUpdateQuantityWithInvalidArguments() {
        for (Long id : INVALID_IDS) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.updateQuantity(id, 1L, 1));
            assertThrows(IllegalArgumentException.class, () -> cartDAO.updateQuantity(1L, id, 1));
        }
        for (Integer quantity : INVALID_QUANTITIES) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.updateQuantity(1L, 1L, quantity));
        }
    }

    @Test
    void testDeleteItem() {
        Long cartId = addCart(addUser("client@example.test"));
        Long otherCartId = addCart(addUser("other@example.test"));
        Long productId = addProduct("Test Brand", "First Product");
        addCartItem(cartId, productId, 2);
        CartItem otherProduct = addCartItem(cartId, addProduct("Test Brand", "Second Product"), 3);
        CartItem otherCartItem = addCartItem(otherCartId, productId, 4);

        cartDAO.deleteItem(cartId, productId);

        assertEquals(List.of(otherProduct), findItems(cartId));
        assertEquals(List.of(otherCartItem), findItems(otherCartId));
    }

    @Test
    void testDeleteItemWithInvalidIds() {
        for (Long id : INVALID_IDS) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.deleteItem(id, 1L));
            assertThrows(IllegalArgumentException.class, () -> cartDAO.deleteItem(1L, id));
        }
    }

    @Test
    void testRemoveItem() {
        Long cartId = addCart(addUser("client@example.test"));
        Long productId = addProduct("Test Brand", "Test Product");
        CartItem item = addCartItem(cartId, productId, 2);

        cartDAO.removeItem(cartId, productId);

        assertEquals(List.of(new CartItem(item.id(), cartId, productId, 1)), findItems(cartId));
    }

    @Test
    void testRemoveItemWithQuantityOne() {
        Long cartId = addCart(addUser("client@example.test"));
        Long productId = addProduct("Test Brand", "Test Product");
        addCartItem(cartId, productId, 1);

        cartDAO.removeItem(cartId, productId);

        assertTrue(findItems(cartId).isEmpty());
    }

    @Test
    void testRemoveItemWithMissingProductInCart() {
        Long cartId = addCart(addUser("client@example.test"));
        Long missingProductId = addProduct("Test Brand", "First Product");
        CartItem other = addCartItem(cartId, addProduct("Test Brand", "Second Product"), 1);

        cartDAO.removeItem(cartId, missingProductId);

        assertEquals(List.of(other), findItems(cartId));
    }

    @Test
    void testRemoveItemWithInvalidIds() {
        for (Long id : INVALID_IDS) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.removeItem(id, 1L));
            assertThrows(IllegalArgumentException.class, () -> cartDAO.removeItem(1L, id));
        }
    }

    @Test
    void testClearAll() {
        Long cartId = addCart(addUser("client@example.test"));
        Long otherCartId = addCart(addUser("other@example.test"));
        Long productId = addProduct("Test Brand", "First Product");
        addCartItem(cartId, productId, 2);
        addCartItem(cartId, addProduct("Test Brand", "Second Product"), 3);
        CartItem other = addCartItem(otherCartId, productId, 4);

        cartDAO.clearAll(cartId);

        assertTrue(findItems(cartId).isEmpty());
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cart WHERE id = ?", Integer.class, cartId));
        assertEquals(List.of(other), findItems(otherCartId));
    }

    @Test
    void testClearAllWithInvalidId() {
        for (Long id : INVALID_IDS) {
            assertThrows(IllegalArgumentException.class, () -> cartDAO.clearAll(id));
        }
    }

    private Long addUser(String email) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO user_account (email, password_hash, first_name, last_name, role)
                VALUES (?, ?, ?, ?, CAST(? AS user_role))
                RETURNING id
                """, Long.class, email, "test-hash", "Anna", "Test", "CLIENT");
    }

    private Long addCart(Long userId) {
        return jdbcTemplate.queryForObject(
                "INSERT INTO cart (user_id) VALUES (?) RETURNING id", Long.class, userId);
    }

    private Long addProduct(String brand, String name) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO product (name, brand, category_type, volume_ml, price, release_year)
                VALUES (?, ?, CAST(? AS category_type), ?, ?, ?)
                RETURNING id
                """, Long.class, name, brand, "PARFUM", 50, new BigDecimal("25.00"), 2025);
    }

    private CartItem addCartItem(Long cartId, Long productId, int quantity) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO cart_item (cart_id, product_id, quantity)
                VALUES (?, ?, ?)
                RETURNING id
                """, Long.class, cartId, productId, quantity);
        return new CartItem(id, cartId, productId, quantity);
    }

    private List<CartItem> findItems(Long cartId) {
        return jdbcTemplate.query("""
                SELECT id, cart_id, product_id, quantity
                FROM cart_item
                WHERE cart_id = ?
                ORDER BY id
                """, (rs, rowNum) -> new CartItem(
                rs.getLong("id"), rs.getLong("cart_id"), rs.getLong("product_id"),
                rs.getInt("quantity")), cartId);
    }
}