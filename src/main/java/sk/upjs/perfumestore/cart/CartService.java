package sk.upjs.perfumestore.cart;

import sk.upjs.perfumestore.exception.NotFoundException;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.product.ProductDAO;

import java.util.Optional;
import sk.upjs.perfumestore.exception.LocalizedException;

public class CartService {

    private final CartDAO cartDAO;
    private final ProductDAO productDAO;

    public CartService(CartDAO cartDAO, ProductDAO productDAO) {
        this.cartDAO = cartDAO;
        this.productDAO = productDAO;
    }

    public Optional<Cart> findByUserId(Long userId) {
        validateUserId(userId);
        return cartDAO.findByUserId(userId);
    }


    public boolean cartExists(Long userId) {
        return findByUserId(userId).isPresent();
    }


    public Cart createCart(Long userId) {
        validateUserId(userId);
        if (cartExists(userId)) {
            throw new IllegalStateException("Cart for user " + userId + " already exists");
        }
        return cartDAO.create(userId);
    }


    public Cart getOrCreateCart(Long userId) {
        return findByUserId(userId).orElseGet(() -> cartDAO.create(userId));
    }


    public void addToCart(Long userId, Long productId, int quantity) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Product id must be strictly positive");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be strictly positive");
        }

        Cart cart = getOrCreateCart(userId);

        int alreadyInCart = cart.items().stream()
                        .filter(item -> item.productId().equals(productId))
                                .mapToInt(CartItem::quantity).sum();

        Product product = productDAO.findById(productId).orElseThrow(()->new NotFoundException("Product not found"));
        if(alreadyInCart + quantity > product.currentStock()) {
            if (alreadyInCart > 0) {
                throw new LocalizedException("error.stockLimitInCart",
                        product.currentStock(), product.name(), product.volumeML(), alreadyInCart);
            }
            throw new LocalizedException("error.stockLimit",
                    product.currentStock(), product.name(), product.volumeML());
        }
        cartDAO.addItem(cart.id(), productId, quantity);
    }

    public void updateQuantity(Long userId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be strictly positive");
        }
        Cart cart = getOrCreateCart(userId);
        cartDAO.updateQuantity(cart.id(), productId, quantity);
    }

    public void deleteItem(Long userId, Long productId) {
        Cart cart = findByUserId(userId).orElseThrow(() -> new IllegalStateException("Cart didnt found"));
        cartDAO.deleteItem(cart.id(), productId);
    }

    public void clearCart(Long userId) {
        cartDAO.findByUserId(userId).ifPresent(cart -> cartDAO.clearAll(cart.id()));
    }

    private void validateUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("User id must be strictly positive");
        }
    }
}
