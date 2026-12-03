package sk.upjs.perfumestore.product;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import sk.upjs.perfumestore.TestFactory;
import sk.upjs.perfumestore.exception.NotFoundException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JdbcProductDAOTest {

    private static final Long MISSING_ID = Long.MAX_VALUE;

    private ProductDAO productDAO;
    private JdbcTransactionManager jdbcTransactionManager;
    private TransactionStatus transaction;

    @BeforeEach
    void setUp() {
        JdbcTemplate jdbcTemplate = TestFactory.INSTANCE.getJdbcTemplate();
        productDAO = new JdbcProductDAO(jdbcTemplate);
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
    void testFindAll() {
        Product active = productDAO.save(newProduct(5, true));
        Product outOffStock = productDAO.save(newProduct(0, true));
        Product inactive = productDAO.save(newProduct(5, false));

        List<Long> products = productDAO.findAll().stream()
                .map(Product::id)
                .toList();

        assertTrue(products.contains(active.id()));
        assertTrue(products.contains(outOffStock.id()));
        assertTrue(products.contains(inactive.id()));
    }

    @Test
    void testFindAllAvailable() {
        Product active = productDAO.save(newProduct(5, true));
        Product outOffStock = productDAO.save(newProduct(0, true));
        Product inactive = productDAO.save(newProduct(5, false));

        List<Long> products = productDAO.findAllAvailable().stream()
                .map(Product::id)
                .toList();

        assertTrue(products.contains(active.id()));
        assertFalse(products.contains(outOffStock.id()));
        assertFalse(products.contains(inactive.id()));
    }

    @Test
    void testFindById() {
        productDAO.save(newProduct(5, true));
        Product expected = productDAO.save(newProduct(5, true));

        Product found = productDAO.findById(expected.id()).orElseThrow();

        assertEquals(expected.id(), found.id());
        assertEquals(expected.name(), found.name());
        assertEquals(5, found.currentStock());
    }

    @Test
    void testSave() {
        Product draft = newProduct(2, true)
                .withCategoryType(Product.CategoryType.COSMETICS)
                .withTargetAudience(null);

        Product saved = productDAO.save(draft);

        assertNotNull(saved.id());
        Product found = productDAO.findById(saved.id()).orElseThrow();
        assertEquals(draft.withId(saved.id()), found);
    }

    @Test
    void testSaveWithNullProduct() {
        assertThrows(NullPointerException.class, () -> productDAO.save(null));
    }

    @Test
    void testSaveWithProductId() {
        Product product = newProduct(2, true).withId(1L);

        assertThrows(NullPointerException.class, () -> productDAO.save(product));
    }

    @Test
    void testIncreaseStock() {
        Product product = productDAO.save(newProduct(5, true));

        int updatedRows = productDAO.increaseStock(product.id(), 4);

        assertEquals(1, updatedRows);
        Product found = productDAO.findById(product.id()).orElseThrow();
        assertEquals(9, found.currentStock());
    }

    @Test
    void testDeleteById() {
        Product product = productDAO.save(newProduct(5, true));

        assertTrue(productDAO.deleteById(product.id()));
        assertTrue(productDAO.findById(product.id()).isEmpty());
        assertFalse(productDAO.deleteById(product.id()));
    }

    @Test
    void testDeleteByIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> productDAO.deleteById(null));
        assertThrows(IllegalArgumentException.class, () -> productDAO.deleteById(0L));
        assertThrows(IllegalArgumentException.class, () -> productDAO.deleteById(-1L));
    }

    @Test
    void testUpdatePrice() {
        Product product = productDAO.save(newProduct(5, true));
        BigDecimal newPrice = new BigDecimal("24.10");

        productDAO.updatePrice(product.id(), newPrice);

        Product found = productDAO.findById(product.id()).orElseThrow();
        assertEquals(newPrice, found.price());
    }

    @Test
    void testUpdatePriceWithInvalidId() {
        BigDecimal newPrice = new BigDecimal("24.10");

        assertThrows(IllegalArgumentException.class, () -> productDAO.updatePrice(null, newPrice));
        assertThrows(IllegalArgumentException.class, () -> productDAO.updatePrice(0L, newPrice));
        assertThrows(IllegalArgumentException.class, () -> productDAO.updatePrice(-1L, newPrice));
    }

    @Test
    void testUpdatePriceWithInvalidPrice() {
        Product product = productDAO.save(newProduct(5, true));
        Long id = product.id();

        assertThrows(IllegalArgumentException.class, () -> productDAO.updatePrice(id, null));
        assertThrows(IllegalArgumentException.class, () -> productDAO.updatePrice(id, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> productDAO.updatePrice(id, new BigDecimal("-0.01")));
        assertEquals(Optional.of(product), productDAO.findById(id));
    }

    @Test
    void testUpdatePriceForMissingProduct() {
        BigDecimal newPrice = new BigDecimal("24.10");

        assertThrows(NotFoundException.class, () -> productDAO.updatePrice(MISSING_ID, newPrice));
    }

    @Test
    void testChangeAvailability() {
        Product product = productDAO.save(newProduct(5, true));

        productDAO.changeAvailability(product.id(), false);
        Product found = productDAO.findById(product.id()).orElseThrow();
        assertFalse(found.isAvailable());
    }

    @Test
    void testChangeAvailabilityWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> productDAO.changeAvailability(null, false));
        assertThrows(IllegalArgumentException.class, () -> productDAO.changeAvailability(0L, false));
        assertThrows(IllegalArgumentException.class, () -> productDAO.changeAvailability(-1L, false));
    }

    @Test
    void testChangeAvailabilityForMissingProduct() {
        assertThrows(NotFoundException.class, () -> productDAO.changeAvailability(MISSING_ID, false));
    }

    @Test
    void testExistByNameVolumeAndYear() {
        Product product = productDAO.save(newProduct(5, true));

        String name = product.name().trim().toLowerCase();
        int volume = product.volumeML();
        int year = product.releaseYear();

        assertTrue(productDAO.existByNameVolumeAndYear(name, volume, year));
        assertFalse(productDAO.existByNameVolumeAndYear(name + "-other", volume, year));
        assertFalse(productDAO.existByNameVolumeAndYear(name, volume + 1, year));
        assertFalse(productDAO.existByNameVolumeAndYear(name, volume, year + 1));
    }

    private Product newProduct(int stock, boolean available) {
        return new Product(
                null,
                "Test Name" + UUID.randomUUID(),
                "Test Brand",
                Product.CategoryType.PARFUM,
                Product.TargetAudience.UNISEX,
                "Test Description",
                100,
                new BigDecimal("10.00"),
                2025,
                stock,
                available
        );
    }
}