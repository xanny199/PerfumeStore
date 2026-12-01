package sk.upjs.perfumestore.supply;


import org.springframework.transaction.annotation.Transactional;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.ProductDAO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public class StockSupplyService {

    private static final BigDecimal MAX_PURCHASE_PRICE = new BigDecimal("99999999.99");

    private final StockSupplyDAO stockSupplyDAO;
    private final ProductDAO productDAO;

    public StockSupplyService(StockSupplyDAO stockSupplyDAO, ProductDAO productDAO) {
        this.stockSupplyDAO = stockSupplyDAO;
        this.productDAO = productDAO;
    }

    public Optional<StockSupply> findLatestStockSupply(Long id) {
        return stockSupplyDAO.findByProductId(id).stream().findFirst();
    }

    @Transactional
    public void receiveSupply(Long productId, String supplierName, int quantity, LocalDate supplyDate, BigDecimal purchasePrice) {
        if (productId == null || productId <= 0) {
            throw new BadRequestException("Select a product");
        }
        String supplier = supplierName == null ? "" : supplierName.strip();
        if (supplier.isEmpty() || supplier.length() > 255) {
            throw new BadRequestException("Enter a supplier name of up to 255 characters");
        }
        if (quantity <= 0) {
            throw new BadRequestException("Quantity must be greater than zero");
        }
        if (supplyDate == null) {
            throw new BadRequestException("Select the supply date");
        }
        if (purchasePrice == null || purchasePrice.signum() < 0
                || purchasePrice.compareTo(MAX_PURCHASE_PRICE) > 0
                || purchasePrice.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("Enter a purchase price between 0 and 99999999.99 with up to two decimals");
        }
        if (productDAO.increaseStock(productId, quantity) != 1) {
            throw new BadRequestException("The selected product is no longer available");
        }

        stockSupplyDAO.save(new StockSupply(null, productId, supplierName, quantity, supplyDate, purchasePrice));
    }
}
