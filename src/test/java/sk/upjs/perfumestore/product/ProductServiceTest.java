package sk.upjs.perfumestore.product;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import sk.upjs.perfumestore.supply.PriceHistory;
import sk.upjs.perfumestore.supply.PriceHistoryDAO;

import java.math.BigDecimal;
import java.time.Year;
import java.time.OffsetDateTime;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.productImage.ProductImageDAO;
import sk.upjs.perfumestore.supply.ProductPriceChange;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ProductServiceTest {

    private static final long PRODUCT_ID = 10L;
    private static final int CURRENT_YEAR = Year.now().getValue();
    private static final BigDecimal OLD_PRICE = new BigDecimal("19.90");
    private static final BigDecimal NEW_PRICE = new BigDecimal("24.50");
    private static final Product PRODUCT = new Product(PRODUCT_ID, "test product", "Test Brand",
            Product.CategoryType.PARFUM, Product.TargetAudience.UNISEX, "Description",
            50, OLD_PRICE, CURRENT_YEAR, 5, true);
    private static final Product DRAFT = PRODUCT.withId(null).withCurrentStock(0).withIsAvailable(false);

    private ProductDAO productDAO;
    private PriceHistoryDAO priceHistoryDAO;
    private ProductImageDAO imageDAO;
    private ProductService service;

    @BeforeEach
    void setUp() {
        productDAO = mock(ProductDAO.class);
        priceHistoryDAO = mock(PriceHistoryDAO.class);
        imageDAO = mock(ProductImageDAO.class);
        service = new ProductService(productDAO, priceHistoryDAO, imageDAO);
    }

    @Test
    void testGetAllAvailableProducts() {
        when(productDAO.findAllAvailable()).thenReturn(List.of(PRODUCT));

        assertEquals(List.of(PRODUCT), service.getAllAvailableProducts());
        verify(productDAO).findAllAvailable();
    }

    @Test
    void testGetAllProducts() {
        List<Product> products = List.of(PRODUCT, PRODUCT.withId(11L).withIsAvailable(false));
        when(productDAO.findAll()).thenReturn(products);

        assertEquals(products, service.getAllProducts());
        verify(productDAO).findAll();
    }

    @Test
    void testGetProductName() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        assertEquals(PRODUCT.name(), service.getProductName(PRODUCT_ID));
    }

    @Test
    void testGetProductNameWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.getProductName(null));
        assertThrows(IllegalArgumentException.class, () -> service.getProductName(0L));
        assertThrows(IllegalArgumentException.class, () -> service.getProductName(-1L));
        verifyNoInteractions(productDAO);
    }

    @Test
    void testGetProductNameWithMissingProduct() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> service.getProductName(PRODUCT_ID));
    }

    @Test
    void testGetProductById() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        assertEquals(PRODUCT, service.getProductById(PRODUCT_ID));
    }

    @Test
    void testGetProductByIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.getProductById(null));
        assertThrows(IllegalArgumentException.class, () -> service.getProductById(0L));
        assertThrows(IllegalArgumentException.class, () -> service.getProductById(-1L));
        verifyNoInteractions(productDAO);
    }

    @Test
    void testGetProductByIdWithMissingProduct() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.getProductById(PRODUCT_ID));
    }

    @Test
    void testIsAvaliableCountForCurrentStock() {
        assertTrue(service.isAvaliableCountForCurrentStock(PRODUCT, 4));
        assertTrue(service.isAvaliableCountForCurrentStock(PRODUCT, 5));
        assertFalse(service.isAvaliableCountForCurrentStock(PRODUCT, 6));
    }

    @Test
    void testIsAvaliableCountForCurrentStockWithInvalidArguments() {
        assertThrows(IllegalArgumentException.class,
                () -> service.isAvaliableCountForCurrentStock(null, 1));
        assertThrows(IllegalArgumentException.class,
                () -> service.isAvaliableCountForCurrentStock(PRODUCT, 0));
        assertThrows(IllegalArgumentException.class,
                () -> service.isAvaliableCountForCurrentStock(PRODUCT, -1));
        verifyNoInteractions(productDAO, priceHistoryDAO);
    }

    @Test
    void testChangePrice() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        service.changePrice(PRODUCT_ID, NEW_PRICE);

        verify(productDAO).updatePrice(PRODUCT_ID, NEW_PRICE);
        ArgumentCaptor<PriceHistory> change = ArgumentCaptor.forClass(PriceHistory.class);
        verify(priceHistoryDAO).save(change.capture());
        assertNull(change.getValue().id());
        assertEquals(PRODUCT_ID, change.getValue().productId());
        assertEquals(OLD_PRICE, change.getValue().oldPrice());
        assertEquals(NEW_PRICE, change.getValue().newPrice());
        assertNotNull(change.getValue().changedAt());
    }

    @Test
    void testChangePriceWithSamePrice() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        service.changePrice(PRODUCT_ID, new BigDecimal("19.9"));

        verify(productDAO, never()).updatePrice(any(), any());
        verifyNoInteractions(priceHistoryDAO);
    }

    @Test
    void testChangePriceWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.changePrice(null, NEW_PRICE));
        assertThrows(IllegalArgumentException.class, () -> service.changePrice(0L, NEW_PRICE));
        assertThrows(IllegalArgumentException.class, () -> service.changePrice(-1L, NEW_PRICE));
        verifyNoInteractions(productDAO, priceHistoryDAO);
    }

    @Test
    void testChangePriceWithInvalidPrice() {
        assertThrows(IllegalArgumentException.class, () -> service.changePrice(PRODUCT_ID, null));
        assertThrows(IllegalArgumentException.class, () -> service.changePrice(PRODUCT_ID, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> service.changePrice(PRODUCT_ID, new BigDecimal("-0.01")));
        assertThrows(IllegalArgumentException.class,
                () -> service.changePrice(PRODUCT_ID, new BigDecimal("24.501")));
        verifyNoInteractions(productDAO, priceHistoryDAO);
    }

    @Test
    void testChangePriceWithMissingProduct() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.changePrice(PRODUCT_ID, NEW_PRICE));
        verify(productDAO, never()).updatePrice(any(), any());
        verifyNoInteractions(priceHistoryDAO);
    }

    @Test
    void testToggleAvailability() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        service.toggleAvailability(PRODUCT_ID);

        verify(productDAO).changeAvailability(PRODUCT_ID, false);
    }

    @Test
    void testToggleAvailabilityWithInactiveProduct() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT.withIsAvailable(false)));

        service.toggleAvailability(PRODUCT_ID);

        verify(productDAO).changeAvailability(PRODUCT_ID, true);
    }

    @Test
    void testToggleAvailabilityWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.toggleAvailability(null));
        assertThrows(IllegalArgumentException.class, () -> service.toggleAvailability(0L));
        assertThrows(IllegalArgumentException.class, () -> service.toggleAvailability(-1L));
        verifyNoInteractions(productDAO);
    }

    @Test
    void testToggleAvailabilityWithMissingProduct() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.toggleAvailability(PRODUCT_ID));
        verify(productDAO, never()).changeAvailability(any(), any());
    }

    @Test
    void testCreateProduct() {
        when(productDAO.existByNameVolumeAndYear(DRAFT.name(), DRAFT.volumeML(), CURRENT_YEAR)).thenReturn(false);
        when(productDAO.save(DRAFT)).thenReturn(PRODUCT);
        Product input = DRAFT.withName("  test product  ")
                .withBrand("  Test Brand  ")
                .withDescription("  Description  ");

        assertEquals(PRODUCT, createProduct(input));
        verify(productDAO).existByNameVolumeAndYear(DRAFT.name(), DRAFT.volumeML(), CURRENT_YEAR);
        verify(productDAO).save(DRAFT);
        verify(imageDAO).save(PRODUCT_ID, "/sk/upjs/perfumestore/images/test-product.png");
    }

    @Test
    void testCreateProductWithZeroQuantity() {
        Product expected = DRAFT.withCurrentStock(0).withIsAvailable(false).withDescription("");
        Product saved = expected.withId(PRODUCT_ID);
        when(productDAO.save(expected)).thenReturn(saved);

        assertEquals(saved, createProduct(DRAFT.withCurrentStock(0).withDescription(null)));
        verify(productDAO).save(expected);
    }

    @Test
    void testCreateProductWithBlankDescription() {
        Product expected = DRAFT.withDescription("");
        Product saved = expected.withId(PRODUCT_ID);
        when(productDAO.save(expected)).thenReturn(saved);

        assertEquals(saved, createProduct(DRAFT.withDescription(" ")));
        verify(productDAO).save(expected);
    }

    @Test
    void testCreateProductWithMissingFields() {
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withName(null)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withName(" ")));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withBrand(null)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withBrand(" ")));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withCategoryType(null)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withTargetAudience(null)));
        verifyNoInteractions(productDAO);
    }

    @Test
    void testCreateProductWithInvalidVolume() {
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withVolumeML(null)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withVolumeML(0)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withVolumeML(-1)));
        verifyNoInteractions(productDAO);
    }

    @Test
    void testCreateProductWithInvalidPrice() {
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withPrice(null)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withPrice(BigDecimal.ZERO)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withPrice(new BigDecimal("-0.01"))));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withPrice(new BigDecimal("19.901"))));
        verifyNoInteractions(productDAO);
    }

    @Test
    void testCreateProductWithInvalidReleaseYear() {
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withReleaseYear(null)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withReleaseYear(1980)));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT.withReleaseYear(CURRENT_YEAR + 1)));
        verifyNoInteractions(productDAO);
    }

    @Test
    void testCreateProductWithDuplicate() {
        when(productDAO.existByNameVolumeAndYear(DRAFT.name(), DRAFT.volumeML(), CURRENT_YEAR)).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT));
        verify(productDAO, never()).save(any());
    }

    @Test
    void testGetProductVolume() {
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        assertEquals(50, service.getProductVolume(PRODUCT_ID));
        assertThrows(IllegalArgumentException.class, () -> service.getProductVolume(null));
        assertThrows(IllegalArgumentException.class, () -> service.getProductVolume(0L));
        assertThrows(NoSuchElementException.class, () -> service.getProductVolume(99L));
    }

    @Test
    void testFindAllProductPriceChanges() {
        var start = OffsetDateTime.parse("2026-01-01T00:00Z");
        var end = start.plusDays(1);
        var changes = List.of(mock(ProductPriceChange.class));
        when(priceHistoryDAO.findProductPriceChanges(start, end)).thenReturn(changes);

        assertEquals(changes, service.findAllProductPriceChanges(start, end));
    }

    @Test
    void testCreateProductWithInvalidImage() {
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT, null));
        assertThrows(IllegalArgumentException.class, () -> createProduct(DRAFT, " "));
        assertThrows(BadRequestException.class, () -> createProduct(DRAFT, "missing-image"));
        verify(productDAO, never()).save(any());
        verifyNoInteractions(imageDAO);
    }

    private Product createProduct(Product product) {
        return createProduct(product, "test-product");
    }

    private Product createProduct(Product product, String imageName) {
        return service.createProduct(product.name(), product.brand(), product.categoryType(),
                product.targetAudience(), product.volumeML(), product.price(), product.releaseYear(),
                product.description(), imageName);
    }
}