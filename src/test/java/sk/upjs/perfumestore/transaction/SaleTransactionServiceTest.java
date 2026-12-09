package sk.upjs.perfumestore.transaction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.perfumestore.cart.Cart;
import sk.upjs.perfumestore.cart.CartDAO;
import sk.upjs.perfumestore.cart.CartItem;
import sk.upjs.perfumestore.exception.NotFoundException;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductDAO;
import sk.upjs.perfumestore.user.UserAccount;
import sk.upjs.perfumestore.user.UserAccountDAO;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static sk.upjs.perfumestore.transaction.SaleTransaction.OrderStatus.*;
import static sk.upjs.perfumestore.transaction.SaleTransaction.TransactionType.*;

class SaleTransactionServiceTest {
    private static final long USER = 10L;
    private static final long CART = 20L;
    private static final long ADDRESS = 30L;
    private static final long PRODUCT = 40L;
    private static final BigDecimal PRICE = new BigDecimal("12.50");
    private static final Product PERFUME = new Product(PRODUCT, "Perfume", "Brand",
            Product.CategoryType.PARFUM, Product.TargetAudience.UNISEX, "", 50, PRICE, 2025, 5, true);
    private static final List<TransactionItem> ITEMS = List.of(new TransactionItem(null, null, PRODUCT, 2, PRICE));
    private static final SaleTransaction ORDER = new SaleTransaction(null, USER, null, ONLINE_ORDER,
            ADDRESS, null, PENDING, new BigDecimal("25.00"), ITEMS);
    private static final SaleTransaction SALE = new SaleTransaction(null, null, USER, IN_STORE_SALE,
            null, null, COMPLETED, new BigDecimal("25.00"), ITEMS);
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-01-10T00:00Z");
    private static final OffsetDateTime END = START.plusDays(1);

    private SaleTransactionDAO sales;
    private UserAccountDAO users;
    private CartDAO carts;
    private ProductDAO products;
    private SaleTransactionService service;

    @BeforeEach
    void setUp() {
        sales = mock(SaleTransactionDAO.class);
        users = mock(UserAccountDAO.class);
        carts = mock(CartDAO.class);
        products = mock(ProductDAO.class);
        service = new SaleTransactionService(sales, users, carts, products);
    }

    @Test
    void testGetUserOrders() {
        when(sales.findByCustomerId(USER)).thenReturn(List.of(ORDER));
        assertEquals(List.of(ORDER), service.getUserOrders(USER));
        assertThrows(IllegalArgumentException.class, () -> service.getUserOrders(null));
        assertThrows(IllegalArgumentException.class, () -> service.getUserOrders(0L));
    }

    @Test
    void testCompleteInStoreSale() {
        when(sales.save(SALE)).thenReturn(SALE.withId(1L));
        assertEquals(SALE.withId(1L), service.completeInStoreSale(USER, List.of(PERFUME), Map.of(PRODUCT, 2)));
        verify(sales).save(SALE);
    }

    @Test
    void testCompleteInStoreSaleWithInvalidInput() {
        var items = List.of(PERFUME);
        var quantities = Map.of(PRODUCT, 2);
        assertThrows(IllegalArgumentException.class, () -> service.completeInStoreSale(null, items, quantities));
        assertThrows(IllegalArgumentException.class, () -> service.completeInStoreSale(0L, items, quantities));
        assertThrows(IllegalArgumentException.class, () -> service.completeInStoreSale(USER, null, quantities));
        assertThrows(IllegalArgumentException.class, () -> service.completeInStoreSale(USER, List.of(), quantities));
        assertThrows(IllegalArgumentException.class, () -> service.completeInStoreSale(USER, items, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.completeInStoreSale(USER, Arrays.asList((Product) null), quantities));
        assertThrows(IllegalArgumentException.class,
                () -> service.completeInStoreSale(USER, List.of(PERFUME.withId(null)), quantities));
        verifyNoInteractions(sales);
    }

    @Test
    void testCompleteInStoreSaleWithoutStock() {
        for (Product product : List.of(PERFUME.withCurrentStock(null), PERFUME.withCurrentStock(1),
                PERFUME.withIsAvailable(false))) {
            var error = assertThrows(IllegalArgumentException.class,
                    () -> service.completeInStoreSale(USER, List.of(product), Map.of(PRODUCT, 2)));
            assertEquals("Insufficient stock for: Perfume", error.getMessage());
        }
        verifyNoInteractions(sales);
    }

    @Test
    void testGetAllOnlineOrders() {
        when(sales.findAll()).thenReturn(List.of(SALE, ORDER));
        assertEquals(List.of(ORDER), service.getAllOnlineOrders());
    }

    @Test
    void testChangeStatusForOrder() {
        var order = ORDER.withId(1L);
        when(sales.changeStatus(1L, COMPLETED)).thenReturn(true);
        assertTrue(service.changeStatusForOrder(order, COMPLETED));
        assertFalse(service.changeStatusForOrder(order, CANCELLED));
        verify(sales).changeStatus(1L, CANCELLED);
    }

    @Test
    void testChangeStatusForOrderWithInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.changeStatusForOrder(null, COMPLETED));
        assertThrows(IllegalArgumentException.class, () -> service.changeStatusForOrder(ORDER, null));
        assertFalse(service.changeStatusForOrder(ORDER, PENDING));
        assertThrows(IllegalArgumentException.class, () -> service.changeStatusForOrder(SALE, CANCELLED));
        assertThrows(IllegalArgumentException.class, () -> service.changeStatusForOrder(ORDER.withStatus(COMPLETED), CANCELLED));
        verifyNoInteractions(sales);
    }

    @Test
    void testGetAllCompletedOrdersForCashier() {
        var cashier = new UserAccount(USER, "cashier@example.com", "A", "B", null, UserAccount.Role.CASHIER, true);
        when(users.findById(USER)).thenReturn(Optional.of(cashier));
        when(sales.findByEmployeeId(USER)).thenReturn(List.of(ORDER, ORDER.withStatus(COMPLETED), SALE));

        assertEquals(List.of(SALE), service.getAllCompletedOrdersForCashier(USER));
    }

    @Test
    void testGetAllCompletedOrdersForCashierWithInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.getAllCompletedOrdersForCashier(null));
        assertThrows(IllegalArgumentException.class, () -> service.getAllCompletedOrdersForCashier(0L));
        when(sales.findByEmployeeId(USER)).thenReturn(null);
        assertThrows(NotFoundException.class, () -> service.getAllCompletedOrdersForCashier(USER));

        when(sales.findByEmployeeId(USER)).thenReturn(List.of());
        var cashier = new UserAccount(USER, "cashier@example.com", "A", "B", null, UserAccount.Role.CASHIER, false);
        when(users.findById(USER)).thenReturn(Optional.of(cashier));
        assertThrows(NotFoundException.class, () -> service.getAllCompletedOrdersForCashier(USER));
        when(users.findById(USER)).thenReturn(Optional.of(cashier.withIsActive(true).withRole(UserAccount.Role.CLIENT)));
        assertThrows(IllegalArgumentException.class, () -> service.getAllCompletedOrdersForCashier(USER));
    }

    @Test
    void testPlaceOnlineOrder() {
        stubCart();
        when(products.findById(PRODUCT)).thenReturn(Optional.of(PERFUME));
        when(sales.save(ORDER)).thenReturn(ORDER.withId(1L));

        assertEquals(ORDER.withId(1L), service.placeOnlineOrder(USER, ADDRESS));

        var calls = inOrder(sales, carts);
        calls.verify(sales).save(ORDER);
        calls.verify(carts).clearAll(CART);
    }

    @Test
    void testPlaceOnlineOrderWithInvalidId() {
        assertThrows(IllegalArgumentException.class, () -> service.placeOnlineOrder(null, ADDRESS));
        assertThrows(IllegalArgumentException.class, () -> service.placeOnlineOrder(0L, ADDRESS));
        assertThrows(IllegalArgumentException.class, () -> service.placeOnlineOrder(USER, null));
        assertThrows(IllegalArgumentException.class, () -> service.placeOnlineOrder(USER, 0L));
        verifyNoInteractions(carts, products, sales);
    }

    @Test
    void testPlaceOnlineOrderWithoutCartOrProduct() {
        assertThrows(NotFoundException.class, () -> service.placeOnlineOrder(USER, ADDRESS));
        when(carts.findByUserId(USER)).thenReturn(Optional.of(new Cart(CART, USER, List.of())));
        assertThrows(NotFoundException.class, () -> service.placeOnlineOrder(USER, ADDRESS));
        stubCart();
        assertThrows(NotFoundException.class, () -> service.placeOnlineOrder(USER, ADDRESS));
        verifyNoInteractions(sales);
        verify(carts, never()).clearAll(any());
    }

    @Test
    void testPlaceOnlineOrderWhenSaveFails() {
        stubCart();
        when(products.findById(PRODUCT)).thenReturn(Optional.of(PERFUME));
        when(sales.save(ORDER)).thenThrow(new IllegalArgumentException("Insufficient stock"));

        assertThrows(IllegalArgumentException.class, () -> service.placeOnlineOrder(USER, ADDRESS));
        verify(carts, never()).clearAll(any());
    }

    @Test
    void testFindAllByTransactionStatus() {
        when(sales.findByStatus(PENDING)).thenReturn(List.of(ORDER));
        assertEquals(List.of(ORDER), service.findAllByTransactionStatus(PENDING));
        assertThrows(IllegalArgumentException.class, () -> service.findAllByTransactionStatus(null));
    }

    @Test
    void testFindAllCompletedTransaction() {
        when(sales.findSaleTransactionsByDateRange(START, END)).thenReturn(List.of(SALE));
        assertEquals(List.of(SALE), service.findAllCompletedTransaction(START, END));
        assertThrows(IllegalArgumentException.class, () -> service.findAllCompletedTransaction(null, END));
        assertThrows(IllegalArgumentException.class, () -> service.findAllCompletedTransaction(START, null));
    }

    @Test
    void testFindAllProductSalesStat() {
        var stats = List.of(new ProductSalesStat(PRODUCT, "Perfume", "Brand", 50, 2, new BigDecimal("25.00")));
        when(sales.findProductSalesStatsByDate(START, END)).thenReturn(stats);
        assertEquals(stats, service.findAllProductSalesStat(START, END));
        assertThrows(IllegalArgumentException.class, () -> service.findAllProductSalesStat(null, END));
        assertThrows(IllegalArgumentException.class, () -> service.findAllProductSalesStat(START, null));
    }

    private void stubCart() {
        when(carts.findByUserId(USER)).thenReturn(Optional.of(
                new Cart(CART, USER, List.of(new CartItem(1L, CART, PRODUCT, 2)))));
    }
}