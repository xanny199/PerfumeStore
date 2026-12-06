package sk.upjs.perfumestore.product.productImage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductImageServiceTest {

    private static final long PRODUCT_ID = 10L;
    private static final String IMAGE_PATH = "/sk/upjs/perfumestore/images/sauvage.jpg";
    private static final ProductImage IMAGE = new ProductImage(1L, PRODUCT_ID, IMAGE_PATH);

    private ProductImageDAO productImageDAO;
    private ProductImageService service;

    @BeforeEach
    void setUp() {
        productImageDAO = mock(ProductImageDAO.class);
        service = new ProductImageService(productImageDAO);
    }

    @Test
    void testGetProductImageByProductId() {
        when(productImageDAO.findByProductId(PRODUCT_ID)).thenReturn(Optional.of(IMAGE));

        assertEquals(Optional.of(IMAGE), service.getProductImageByProductId(PRODUCT_ID));
        verify(productImageDAO).findByProductId(PRODUCT_ID);
    }

    @Test
    void testGetProductImageByProductIdWithMissingImage() {
        when(productImageDAO.findByProductId(PRODUCT_ID)).thenReturn(Optional.empty());

        assertTrue(service.getProductImageByProductId(PRODUCT_ID).isEmpty());
    }

    @Test
    void testGetProductImageByProductIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.getProductImageByProductId(null));
        assertThrows(IllegalArgumentException.class, () -> service.getProductImageByProductId(0L));
        assertThrows(IllegalArgumentException.class, () -> service.getProductImageByProductId(-1L));
        verifyNoInteractions(productImageDAO);
    }

    @Test
    void testSave() {
        when(productImageDAO.save(PRODUCT_ID, IMAGE_PATH)).thenReturn(IMAGE);

        ProductImage saved = service.save(PRODUCT_ID, "  " + IMAGE_PATH + "  ");

        assertEquals(IMAGE, saved);
        verify(productImageDAO).save(PRODUCT_ID, IMAGE_PATH);
    }

    @Test
    void testSaveWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.save(null, IMAGE_PATH));
        assertThrows(IllegalArgumentException.class, () -> service.save(0L, IMAGE_PATH));
        assertThrows(IllegalArgumentException.class, () -> service.save(-1L, IMAGE_PATH));
        verifyNoInteractions(productImageDAO);
    }

    @Test
    void testSaveWithBlankPath() {
        assertThrows(IllegalArgumentException.class, () -> service.save(PRODUCT_ID, null));
        assertThrows(IllegalArgumentException.class, () -> service.save(PRODUCT_ID, " "));
        verifyNoInteractions(productImageDAO);
    }

    @Test
    void testSaveWithInvalidPath() {
        assertThrows(IllegalArgumentException.class, () -> service.save(PRODUCT_ID, "/images/sauvage.jpg"));
        verifyNoInteractions(productImageDAO);
    }

    @Test
    void testSaveWithMissingResource() {
        assertThrows(IllegalArgumentException.class,
                () -> service.save(PRODUCT_ID, "/sk/upjs/perfumestore/images/missing-test-image.jpg"));
        verifyNoInteractions(productImageDAO);
    }

    @Test
    void testDeleteByProductId() {
        service.deleteByProductId(PRODUCT_ID);

        verify(productImageDAO).deleteByProductId(PRODUCT_ID);
    }

    @Test
    void testDeleteByProductIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.deleteByProductId(null));
        assertThrows(IllegalArgumentException.class, () -> service.deleteByProductId(0L));
        assertThrows(IllegalArgumentException.class, () -> service.deleteByProductId(-1L));
        verifyNoInteractions(productImageDAO);
    }
}