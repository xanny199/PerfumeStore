package sk.upjs.perfumestore.product.productImage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JdbcProductImageDAOTest {

    private static final String IMAGE_PATH = "/sk/upjs/perfumestore/images/test.jpg";

    private JdbcTemplate  jdbcTemplate;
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
        addImage(addProduct());
        ProductImage other = addImage(addProduct());

        productImageDAO.deleteByProductId(productId);

        assertTrue(productImageDAO.findByProductId(productId).isEmpty());
        assertEquals(Optional.of(other), productImageDAO.findByProductId(other.productId()));
    }

    private Long addProduct() {
        return jdbcTemplate.queryForObject("""
                INSERT INTO product (name, brand, category_type, volume_ml, price, release_year)
                VALUES ('Test Product', 'Test Brand', 'PARFUM', 50, 25.00, 2025)
                RETURNING id
                """, Long.class);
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