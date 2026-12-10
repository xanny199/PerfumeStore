package sk.upjs.perfumestore.supply;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.ProductDAO;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class StockSupplyServiceTest {
    private static final long PRODUCT_ID = 10L;
    private static final LocalDate DATE = LocalDate.of(2026, 1, 10);

    private ProductDAO productDAO;
    private StockSupplyDAO supplyDAO;
    private StockSupplyService service;

    @BeforeEach
    void setUp() {
        productDAO = mock(ProductDAO.class);
        supplyDAO = mock(StockSupplyDAO.class);
        service = new StockSupplyService(supplyDAO, productDAO);
    }

    @Test
    void testReceiveSupply() {
        when(productDAO.increaseStock(PRODUCT_ID, 5)).thenReturn(1);

        service.receiveSupply(PRODUCT_ID, "Supplier", "5", DATE, "7.50");

        var calls = inOrder(productDAO, supplyDAO);
        calls.verify(productDAO).increaseStock(PRODUCT_ID, 5);
        calls.verify(supplyDAO).save(new StockSupply(null, PRODUCT_ID, "Supplier", 5, DATE,
                new BigDecimal("7.50")));
    }

    @Test
    void testReceiveSupplyWithInvalidProduct() {
        assertThrows(BadRequestException.class, () -> service.receiveSupply(null, "Supplier", "5", DATE, "7.50"));
        assertThrows(BadRequestException.class, () -> service.receiveSupply(0L, "Supplier", "5", DATE, "7.50"));
        verifyNoInteractions(productDAO, supplyDAO);
    }

    @Test
    void testReceiveSupplyWithInvalidSupplier() {
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, null, "5", DATE, "7.50"));
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, " ", "5", DATE, "7.50"));
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "a".repeat(256), "5", DATE, "7.50"));
        verifyNoInteractions(productDAO, supplyDAO);
    }

    @Test
    void testReceiveSupplyWithInvalidQuantity() {
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", null, DATE, "7.50"));
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", " ", DATE, "7.50"));
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", "0", DATE, "7.50"));
        assertThrows(NumberFormatException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", "2.5", DATE, "7.50"));
        verifyNoInteractions(productDAO, supplyDAO);
    }

    @Test
    void testReceiveSupplyWithoutDate() {
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", "5", null, "7.50"));
        verifyNoInteractions(productDAO, supplyDAO);
    }

    @Test
    void testReceiveSupplyWithInvalidPrice() {
        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", "5", DATE, null));
        for (String price : new String[]{" ", "0", "-1", "100000000", "0.001"}) {
            assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", "5", DATE, price));
        }
        assertThrows(NumberFormatException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", "5", DATE, "abc"));
        verifyNoInteractions(productDAO, supplyDAO);
    }

    @Test
    void testReceiveSupplyWithMissingProduct() {
        when(productDAO.increaseStock(PRODUCT_ID, 5)).thenReturn(0);

        assertThrows(BadRequestException.class, () -> service.receiveSupply(PRODUCT_ID, "Supplier", "5", DATE, "7.50"));
        verifyNoInteractions(supplyDAO);
    }
}