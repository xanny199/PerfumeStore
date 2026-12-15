package sk.upjs.perfumestore.product;

import org.springframework.transaction.annotation.Transactional;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.productImage.ProductImageDAO;
import sk.upjs.perfumestore.supply.PriceHistory;
import sk.upjs.perfumestore.supply.PriceHistoryDAO;
import sk.upjs.perfumestore.supply.ProductPriceChange;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.Year;
import java.util.List;

public class ProductService {

    private final ProductDAO productDAO;
    private final PriceHistoryDAO priceHistoryDAO;
    private final ProductImageDAO productImageDAO;

    public ProductService(ProductDAO productDAO, PriceHistoryDAO priceHistoryDAO, ProductImageDAO productImageDAO) {
        this.productDAO = productDAO;
        this.priceHistoryDAO = priceHistoryDAO;
        this.productImageDAO = productImageDAO;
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

    public Integer getProductVolume(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Product id must be greater than zero");
        }
        return productDAO.findById(id).orElseThrow().volumeML();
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

    @Transactional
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

    @Transactional
    public Product createProduct(String name, String brand, Product.CategoryType category,
                                 Product.TargetAudience audience, Integer volume, BigDecimal price,
                                 Integer releaseYear, String description, String imageName) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name must not be null or blank");
        }
        if (brand == null || brand.isBlank()) {
            throw new IllegalArgumentException("Product brand must not be null or blank");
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
            throw new NumberFormatException("Product price must be greater then zero");
        }
        if (price.scale() > 2) {
            throw new NumberFormatException("Price can have at most 2 decimal places");
        }
        int currentYear = Year.now().getValue();
        if (releaseYear == null || releaseYear <= 1980 || releaseYear > currentYear) {
            throw new IllegalArgumentException("Release year must be between 1980 and " + currentYear);
        }

        String cleanName = name.trim().replaceAll("\\s+", " ");

        if (productDAO.existByNameVolumeAndYear(cleanName.toLowerCase(), volume, releaseYear)) {
            throw new IllegalArgumentException("Product " + cleanName + " " + volume + "ml " + releaseYear + " already exists");
        }
        String cleanDescription = (description == null || description.isBlank()) ? "" : description.trim();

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
                0,
                false
        );

        if (imageName == null || imageName.isBlank()) {
            throw new IllegalArgumentException("Image name cannot be empty");
        }
        String imagePath = null;
        if (category == Product.CategoryType.PARFUM){
            imagePath = "/sk/upjs/perfumestore/images/parfums/" + imageName.trim() + ".png";
        }else if(category == Product.CategoryType.COSMETICS){
            imagePath = "/sk/upjs/perfumestore/images/cosmetics/" + imageName.trim() + ".png";
        }else if(category == Product.CategoryType.HOME_FRAGRANCE){
            imagePath = "/sk/upjs/perfumestore/images/home-fragrance/" + imageName.trim() + ".png";
        }

        if (ProductService.class.getResource(imagePath) == null) {
            throw new BadRequestException("Image does not exist in resources");
        }

        Product savedProduct = productDAO.save(newProduct);
        productImageDAO.save(savedProduct.id(), imagePath);
        return savedProduct;
    }

    public List<ProductPriceChange> findAllProductPriceChanges(OffsetDateTime startDate, OffsetDateTime endDate) {
        return priceHistoryDAO.findProductPriceChanges(startDate, endDate);
    }
}
