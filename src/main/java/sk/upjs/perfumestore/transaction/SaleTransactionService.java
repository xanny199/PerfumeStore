package sk.upjs.perfumestore.transaction;

import org.springframework.transaction.annotation.Transactional;
import sk.upjs.perfumestore.cart.Cart;
import sk.upjs.perfumestore.cart.CartDAO;
import sk.upjs.perfumestore.cart.CartItem;
import sk.upjs.perfumestore.exception.NotFoundException;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductDAO;
import sk.upjs.perfumestore.user.DeliveryAddress;
import sk.upjs.perfumestore.user.UserAccount;
import sk.upjs.perfumestore.user.UserAccountDAO;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SaleTransactionService {

    private final SaleTransactionDAO saleTransactionDao;
    private final UserAccountDAO userAccountDao;
    private final CartDAO cartDao;
    private final ProductDAO productDao;

    public SaleTransactionService(SaleTransactionDAO saleTransactionDao, UserAccountDAO userAccountDao, CartDAO cartDao, ProductDAO productDao) {
        this.saleTransactionDao = saleTransactionDao;
        this.userAccountDao = userAccountDao;
        this.cartDao = cartDao;
        this.productDao = productDao;
    }

    public List<SaleTransaction> getUserOrders(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Invalid user id");
        }

        return saleTransactionDao.findByCustomerId(userId);
    }

    @Transactional
    public SaleTransaction completeInStoreSale(Long employeeId, List<Product> products, Map<Long, Integer> quantities) {
        if (employeeId == null || employeeId <= 0) {
            throw new IllegalArgumentException("Invalid employee ID");
        }

        if (products == null || products.isEmpty()) {
            throw new IllegalArgumentException("Sale cannot be empty");
        }

        if (quantities == null) {
            throw new IllegalArgumentException("Quantities cannot be null");
        }

        List<TransactionItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Product product : products) {

            if (product == null || product.id() == null) {
                throw new IllegalArgumentException("Invalid product");
            }

            int quantity = quantities.get(product.id());

            if (product.currentStock() == null ||
                    quantity > product.currentStock() ||
                    !product.isAvailable()) {
                throw new IllegalArgumentException(
                        "Insufficient stock for: " + product.name()
                );
            }

            TransactionItem item = new TransactionItem(
                    null,
                    null,
                    product.id(),
                    quantity,
                    product.price()
            );
            items.add(item);
            total = total.add(product.price().multiply(BigDecimal.valueOf(quantity)));
        }

        SaleTransaction sale =  new SaleTransaction(
                null,
                null,
                employeeId,
                SaleTransaction.TransactionType.IN_STORE_SALE,
                null,
                null,
                SaleTransaction.OrderStatus.COMPLETED,
                total,
                items
        );

        return saleTransactionDao.save(sale);
    }

    public List<SaleTransaction> getAllOnlineOrders() {
        return saleTransactionDao.findAll().stream().filter(
                order -> order.transactionType().equals(SaleTransaction.TransactionType.ONLINE_ORDER)
        ).toList();
    }

    @Transactional
    public boolean changeStatusForOrder(SaleTransaction saleTransaction, SaleTransaction.OrderStatus orderStatus) {
        if (saleTransaction == null || orderStatus == null) {
            throw new IllegalArgumentException("Invalid saleTransaction");
        }

        if (orderStatus.equals(SaleTransaction.OrderStatus.PENDING)) {
            return false;
        }

        if (!saleTransaction.transactionType().equals(SaleTransaction.TransactionType.ONLINE_ORDER)) {
            throw new IllegalArgumentException("You cannot change the status if the SaleTransaction is not of type ONLINE_ORDER.");
        }

        if (!saleTransaction.status().equals(SaleTransaction.OrderStatus.PENDING)) {
            throw new IllegalArgumentException("To change its status, a SaleTransaction must have the status PENDING.");
        }

        return saleTransactionDao.changeStatus(saleTransaction.id(), orderStatus);
    }

    public List<SaleTransaction> getAllCompletedOrdersForCashier(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid cashier id");
        }

        if (saleTransactionDao.findByEmployeeId(id) == null) {
            throw new NotFoundException("There is no order with this id");
        }

        if (!userAccountDao.findById(id).orElseThrow().isActive()) {
            throw new NotFoundException("There is no active user account with this id");
        }

        if (userAccountDao.findById(id).orElseThrow().role() != UserAccount.Role.CASHIER) {
            throw new IllegalArgumentException("The account must belong to the cashier.");
        }

        return saleTransactionDao.findByEmployeeId(id).stream()
                .filter(order -> order.status().equals(SaleTransaction.OrderStatus.COMPLETED)
                        && order.transactionType().equals(SaleTransaction.TransactionType.IN_STORE_SALE))
                .toList();
    }

    @Transactional
    public SaleTransaction placeOnlineOrder(Long customerId, Long deliveryAddressId) {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Invalid customer id");
        }
        if (deliveryAddressId == null || deliveryAddressId <= 0) {
            throw new IllegalArgumentException("Invalid delivery address id");
        }

        Cart cart = cartDao.findByUserId(customerId).orElseThrow(() -> new NotFoundException("There is no cart with this id"));
        if(cart.items().isEmpty()) {
            throw new NotFoundException("Cart is empty");
        }
        List<TransactionItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for(CartItem item : cart.items()) {
            Product product = productDao.findById(item.productId()).orElseThrow(() -> new NotFoundException("There is no product with this id" + item.productId()));
            if (!product.isAvailable()) {
                throw new NotFoundException(product.name() + " (" + product.volumeML() + " ml) is no longer available");
            }
            if (product.currentStock() < item.quantity()) {
                throw new IllegalArgumentException("Not enough " + product.name() + " (" + product.volumeML()
                        + " ml) in stock. Available: " + product.currentStock());
            }
            items.add(new TransactionItem(
                    null,
                    null,
                    product.id(),
                    item.quantity(),
                    product.price()
            ));
            total = total.add(product.price().multiply(BigDecimal.valueOf(item.quantity())));
        }
        SaleTransaction order = new SaleTransaction(
                null,
                customerId,
                null,
                SaleTransaction.TransactionType.ONLINE_ORDER,
                deliveryAddressId,
                null,
                SaleTransaction.OrderStatus.PENDING,
                total,
                items
        );
        SaleTransaction saved = saleTransactionDao.save(order);
        cartDao.clearAll(cart.id());
        return saved;
    }

    public List<SaleTransaction> findAllByTransactionStatus(SaleTransaction.OrderStatus orderStatus) {
        if (orderStatus == null) {
            throw new IllegalArgumentException("Invalid order status");
        }
        return saleTransactionDao.findByStatus(orderStatus);
    }

    public List<SaleTransaction> findAllCompletedTransaction(OffsetDateTime start, OffsetDateTime end) {
        if(start == null || end == null) {
            throw new IllegalArgumentException("Invalid start or end date");
        }
        return saleTransactionDao.findSaleTransactionsByDateRange(start, end);
    }

    public List<ProductSalesStat> findAllProductSalesStat(OffsetDateTime start,  OffsetDateTime end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Invalid start or end time");
        }

        return saleTransactionDao.findProductSalesStatsByDate(start, end);
    }
}