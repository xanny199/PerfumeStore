package sk.upjs.perfumestore.product.productImage;

import java.util.Optional;

public class ProductImageService {

    private final ProductImageDAO productImageDAO;

    public ProductImageService(ProductImageDAO productImageDAO) {
        this.productImageDAO = productImageDAO;
    }

    public Optional<ProductImage> getProductImageByProductId(Long productId) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Product ID must by strictly positive");
        }
        return productImageDAO.findByProductId(productId);
    }

    public void deleteByProductId(Long productId) {
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Product ID must by strictly positive");
        }
        productImageDAO.deleteByProductId(productId);
    }
}
