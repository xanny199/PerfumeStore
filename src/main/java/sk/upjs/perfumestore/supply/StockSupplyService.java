package sk.upjs.perfumestore.supply;


import org.springframework.transaction.annotation.Transactional;
import sk.upjs.perfumestore.exception.BadRequestException;
import sk.upjs.perfumestore.product.ProductDAO;

import java.math.BigDecimal;
import java.time.LocalDate;

public class StockSupplyService {

    private static final BigDecimal MAX_PURCHASE_PRICE = new BigDecimal("99999999.99");

    private final StockSupplyDAO stockSupplyDAO;
    private final ProductDAO productDAO;

    public StockSupplyService(StockSupplyDAO stockSupplyDAO, ProductDAO productDAO) {
        this.stockSupplyDAO = stockSupplyDAO;
        this.productDAO = productDAO;
    }

    @Transactional
    public void receiveSupply(Long productId, String supplierName, String quantity, LocalDate supplyDate, String purchasePrice) {
        if (productId == null || productId <= 0) {
            throw new BadRequestException("error.supplyProduct");
        }

        String supplier = supplierName == null ? "" : supplierName.strip();
        if (supplier.isEmpty() || supplier.length() > 255) {
            throw new BadRequestException("error.supplySupplier");
        }

        if (quantity == null || quantity.isBlank()) {
            throw new BadRequestException("error.supplyQuantity");
        }

        int quantityToInt = Integer.parseInt(quantity);
        if (quantityToInt <= 0) {
            throw new BadRequestException("error.supplyQuantityPositive");
        }

        if (supplyDate == null) {
            throw new BadRequestException("error.supplyDate");
        }

        if (purchasePrice == null || purchasePrice.isBlank()) {
            throw new BadRequestException("error.supplyPrice");
        }

        var purchasePriceToBigDecimal = new BigDecimal(purchasePrice);
        if (purchasePriceToBigDecimal.signum() <= 0
                || purchasePriceToBigDecimal.compareTo(MAX_PURCHASE_PRICE) > 0
                || purchasePriceToBigDecimal.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("error.supplyPriceRange");
        }

        if (productDAO.increaseStock(productId, quantityToInt) != 1) {
            throw new BadRequestException("error.supplyProductUnavailable");
        }

        stockSupplyDAO.save(new StockSupply(null, productId, supplierName, quantityToInt, supplyDate, purchasePriceToBigDecimal));
    }
}
