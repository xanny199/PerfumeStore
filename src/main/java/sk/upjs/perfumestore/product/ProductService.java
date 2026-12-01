package sk.upjs.perfumestore.product;

import sk.upjs.perfumestore.supply.PriceHistory;
import sk.upjs.perfumestore.supply.PriceHistoryDAO;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

public class ProductService {

    private final ProductDAO productDAO;
    private final PriceHistoryDAO priceHistoryDAO;

    public ProductService(ProductDAO productDAO, PriceHistoryDAO priceHistoryDAO) {
        this.productDAO = productDAO;
        this.priceHistoryDAO = priceHistoryDAO;
    }

    public List<Product> getAllAvailableProducts() {
        return productDAO.findAllAvailable();
    }

    public List<Product> getAllProducts() {
        return productDAO.findAll();
    }

    public String getProductName(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Product id must be greater than zero");
        }
        return productDAO.findById(id).orElseThrow().name();
    }


    public Product getProductById(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Product id must be greater than zero");
        }
        return productDAO.findById(id).orElseThrow(() -> new IllegalArgumentException("Product not found"));
    }

    public boolean isAvaliableCountForCurrentStock(Product product, int count) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (count <= 0) {
            throw new IllegalArgumentException("Count must be greater than zero");
        }

        return (product.currentStock() - count) >= 0;
    }

    public void changePrice(Long productId, BigDecimal newPrice) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Product id must be greater than zero");
        }
        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("New price must be greater than zero");
        }
        if (newPrice.scale() > 2) {
            throw new IllegalArgumentException("Price can have at most 2 decimal places");
        }
        Product product = productDAO.findById(productId).orElseThrow(() -> new IllegalArgumentException("Product not found"));
        BigDecimal oldPrice = product.price();
        if (oldPrice.compareTo(newPrice) == 0) {
            return;
        }
        productDAO.updatePrice(productId, newPrice);
        priceHistoryDAO.save(new PriceHistory(null, productId, oldPrice, newPrice, OffsetDateTime.now()));
    }

    public void toggleAvailability(Long productId) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Product id must be greater than zero");
        }
        Product product = productDAO.findById(productId).orElseThrow(() -> new IllegalArgumentException("Product not found"));
        productDAO.changeAvailability(productId, !product.isAvailable());
    }

    public Product createProduct(String name, String brand, Product.CategoryType category,
                                 Product.TargetAudience audience, Integer volume, BigDecimal price,
                                 Integer releaseYear, String description,Integer quantity) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name must not be null or blank");
        }
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("Product name must not be null or blank");
        }
        if (category == null) {
            throw new IllegalArgumentException("Product category must not be null");
        }
        if (audience == null) {
            throw new IllegalArgumentException("Product audience must not be null");
        }
        if (volume == null || volume <= 0) {
            throw new IllegalArgumentException("Product volume must be greater then zero");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Product price must be greater then zero");
        }
        if (price.scale() > 2) {
            throw new IllegalArgumentException("Price can have at most 2 decimal places");
        }
        int currentYear = Year.now().getValue();
        if (releaseYear == null || releaseYear <= 1980 || releaseYear > currentYear) {
            throw new IllegalArgumentException("Release year must be between 1980 and " + currentYear);
        }
        if(quantity == null || quantity < 0) {
            throw new IllegalArgumentException("Product quantity must be greater then zero");
        }

        String cleanName = name.trim();

        if (productDAO.existByNameVolumeAndYear(cleanName, volume, currentYear)) {
            throw new IllegalArgumentException("Product " + name + volume + releaseYear + "already exists");
        }
        String cleanDescription = (description == null || description.isBlank()) ? "" : description.trim();
        boolean isAvailable = quantity > 0;
        Product newProduct = new Product(
                null,
                cleanName,
                brand.trim(),
                category,
                audience,
                cleanDescription,
                volume,
                price,
                releaseYear,
                quantity,
                isAvailable,
                new ArrayList<>()
        );
        return productDAO.save(newProduct);
    }
}
