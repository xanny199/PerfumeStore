package sk.upjs.perfumestore.product.productImage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JdbcProductImageDAOTest {

    private static final String IMAGE_PATH = "/sk/upjs/perfumestore/images/test.jpg";

    private JdbcTemplate jdbcTemplate;
    private ProductImageDAO productImageDAO;
    private JdbcTransactionManager jdbcTransactionManager;
    private TransactionStatus transaction;

    @BeforeEach
    void setUp() {
        jdbcTemplate = TestFactory.INSTANCE.getJdbcTemplate();
        productImageDAO = new JdbcProductImageDAO(jdbcTemplate);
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
    void testFindByProductId() {
        addImage(addProduct());
        Long productId = addProduct();
        ProductImage productImage = addImage(productId);

        assertEquals(Optional.of(productImage), productImageDAO.findByProductId(productId));
    }

    @Test
    void testSave() {
        Long productId = addProduct();

        ProductImage saved = productImageDAO.save(productId, IMAGE_PATH);

        assertNotNull(saved.id());
        assertEquals(productId, saved.productId());
        assertEquals(IMAGE_PATH, saved.imagePath());
        assertEquals(Optional.of(saved), productImageDAO.findByProductId(productId));
    }

    @Test
    void testDeleteByProductId() {
        Long productId = addProduct();
        addImage(productId);
        ProductImage other = addImage(addProduct());

        productImageDAO.deleteByProductId(productId);

        assertTrue(productImageDAO.findByProductId(productId).isEmpty());
        assertEquals(Optional.of(other), productImageDAO.findByProductId(other.productId()));
    }

    @Test
    void testSaveWithExistingImage() {
        Long productId = addProduct();
        ProductImage original = addImage(productId);
        String newPath = "/sk/upjs/perfumestore/images/new.png";

        ProductImage saved = productImageDAO.save(productId, " " + newPath + " ");

        assertEquals(new ProductImage(original.id(), productId, newPath), saved);
    }

    @Test
    void testFindByProductIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.findByProductId(null));
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.findByProductId(0L));
    }

    @Test
    void testSaveWithInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.save(null, IMAGE_PATH));
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.save(0L, IMAGE_PATH));
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.save(1L, null));
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.save(1L, " "));
    }

    @Test
    void testDeleteByProductIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.deleteByProductId(null));
        assertThrows(IllegalArgumentException.class, () -> productImageDAO.deleteByProductId(0L));
    }

    private Long addProduct() {
        return jdbcTemplate.queryForObject("""
                INSERT INTO product (name, brand, category_type, volume_ml, price, release_year)
                VALUES (?, ?, CAST(? AS category_type), ?, ?, ?)
                RETURNING id
                """, Long.class, "Test Product", "Test Brand", "PARFUM", 50, new BigDecimal("25.00"), 2025);
    }

    private ProductImage addImage(Long productId) {
        Long id = jdbcTemplate.queryForObject("""
                INSERT INTO product_image (product_id, image_path)
                VALUES (?, ?)
                RETURNING id
                """, Long.class, productId, IMAGE_PATH);
        return new ProductImage(id, productId, IMAGE_PATH);
    }
}