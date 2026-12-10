package sk.upjs.perfumestore.cart;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductDAO;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CartServiceTest {

    private static final long USER_ID = 10L;
    private static final long CART_ID = 20L;
    private static final long PRODUCT_ID = 30L;
    private static final Cart CART = new Cart(CART_ID, USER_ID, List.of());
    private static final Product PRODUCT = new Product(
            PRODUCT_ID, "Test Perfume", "Test Brand", Product.CategoryType.PARFUM, Product.TargetAudience.UNISEX,
            null, 100, new BigDecimal("100.00"), 2020, 10, true
    );

    private ProductDAO productDAO;

    private CartDAO cartDAO;
    private CartService service;

    @BeforeEach
    void setUp() {
        cartDAO = mock(CartDAO.class);
        productDAO = mock(ProductDAO.class);
        service = new CartService(cartDAO, productDAO);
    }

    @Test
    void testFindByUserId() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));

        assertEquals(Optional.of(CART), service.findByUserId(USER_ID));
    }

    @Test
    void testFindByUserIdWithoutCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertTrue(service.findByUserId(USER_ID).isEmpty());
    }

    @Test
    void testFindByUserIdWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.findByUserId(null));
        assertThrows(IllegalArgumentException.class, () -> service.findByUserId(0L));
        assertThrows(IllegalArgumentException.class, () -> service.findByUserId(-1L));

        verifyNoInteractions(cartDAO);
    }

    @Test
    void testCartExists() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));

        assertTrue(service.cartExists(USER_ID));
    }

    @Test
    void testCartExistsWithoutCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertFalse(service.cartExists(USER_ID));
    }

    @Test
    void testCreateCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(cartDAO.create(USER_ID)).thenReturn(CART);

        assertEquals(CART, service.createCart(USER_ID));
        verify(cartDAO).create(USER_ID);
    }

    @Test
    void testCreateCartWithExistingCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));

        assertThrows(IllegalStateException.class, () -> service.createCart(USER_ID));
        verify(cartDAO, never()).create(any());
    }

    @Test
    void testGetOrCreateCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));

        assertEquals(CART, service.getOrCreateCart(USER_ID));
        verify(cartDAO, never()).create(any());
    }

    @Test
    void testGetOrCreateCartWithoutCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(cartDAO.create(USER_ID)).thenReturn(CART);

        assertEquals(CART, service.getOrCreateCart(USER_ID));
        verify(cartDAO).create(USER_ID);
    }

    @Test
    void testAddToCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        service.addToCart(USER_ID, PRODUCT_ID, 2);

        verify(cartDAO).addItem(CART_ID, PRODUCT_ID, 2);
    }

    @Test
    void testAddToCartWithoutCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(cartDAO.create(USER_ID)).thenReturn(CART);
        when(productDAO.findById(PRODUCT_ID)).thenReturn(Optional.of(PRODUCT));

        service.addToCart(USER_ID, PRODUCT_ID, 2);

        var calls = inOrder(cartDAO);
        calls.verify(cartDAO).create(USER_ID);
        calls.verify(cartDAO).addItem(CART_ID, PRODUCT_ID, 2);
    }

    @Test
    void testAddToCartWithInvalidProductId() {
        assertThrows(IllegalArgumentException.class, () -> service.addToCart(USER_ID, null, 2));
        assertThrows(IllegalArgumentException.class, () -> service.addToCart(USER_ID, 0L, 2));
        assertThrows(IllegalArgumentException.class, () -> service.addToCart(USER_ID, -1L, 2));

        verifyNoInteractions(cartDAO);
    }

    @Test
    void testAddToCartWithInvalidQuantity() {
        assertThrows(IllegalArgumentException.class, () -> service.addToCart(USER_ID, PRODUCT_ID, 0));
        assertThrows(IllegalArgumentException.class, () -> service.addToCart(USER_ID, PRODUCT_ID, -1));

        verifyNoInteractions(cartDAO);
    }

    @Test
    void testUpdateQuantity() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));

        service.updateQuantity(USER_ID, PRODUCT_ID, 3);

        verify(cartDAO).updateQuantity(CART_ID, PRODUCT_ID, 3);
    }

    @Test
    void testUpdateQuantityWithInvalidQuantity() {
        assertThrows(IllegalArgumentException.class, () -> service.updateQuantity(USER_ID, PRODUCT_ID, 0));
        assertThrows(IllegalArgumentException.class, () -> service.updateQuantity(USER_ID, PRODUCT_ID, -1));

        verifyNoInteractions(cartDAO);
    }

    @Test
    void testDeleteItem() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));

        service.deleteItem(USER_ID, PRODUCT_ID);

        verify(cartDAO).deleteItem(CART_ID, PRODUCT_ID);
    }

    @Test
    void testDeleteItemWithoutCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> service.deleteItem(USER_ID, PRODUCT_ID));
        verify(cartDAO).findByUserId(USER_ID);
        verifyNoMoreInteractions(cartDAO);
    }

    @Test
    void testClearCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.of(CART));

        service.clearCart(USER_ID);

        verify(cartDAO).clearAll(CART_ID);
    }

    @Test
    void testClearCartWithoutCart() {
        when(cartDAO.findByUserId(USER_ID)).thenReturn(Optional.empty());

        service.clearCart(USER_ID);

        verify(cartDAO).findByUserId(USER_ID);
        verifyNoMoreInteractions(cartDAO);
    }
}
