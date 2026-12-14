package sk.upjs.perfumestore.product.productImage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductImageServiceTest {

    private static final long PRODUCT_ID = 10L;
    private static final String IMAGE_PATH = "/sk/upjs/perfumestore/images/test-product.png";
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