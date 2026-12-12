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
            throw new BadRequestException("Select a product");
        }

        String supplier = supplierName == null ? "" : supplierName.strip();
        if (supplier.isEmpty() || supplier.length() > 255) {
            throw new BadRequestException("Enter a supplier name");
        }

        if (quantity == null || quantity.isBlank()) {
            throw new BadRequestException("Enter the quantity");
        }

        if (!quantity.matches("[0-9]+")) {
            throw new BadRequestException("Quantity should be a number");
        }

        int quantityToInt = Integer.parseInt(quantity);
        if (quantityToInt <= 0) {
            throw new BadRequestException("Quantity must be greater than zero");
        }

        if (supplyDate == null) {
            throw new BadRequestException("Select the supply date");
        }

        if (purchasePrice == null || purchasePrice.isBlank()) {
            throw new BadRequestException("Enter the purchase price");
        }

        String priceText = purchasePrice.strip();
        if (!priceText.matches("[0-9]+([.,][0-9]{1,2})?")) {
            throw new BadRequestException("Enter a purchase price between 0 and 99999999.99 with up to two decimals");
        }

        var purchasePriceToBigDecimal = new BigDecimal(priceText.replaceAll(",", "."));
        if (purchasePriceToBigDecimal.signum() <= 0
                || purchasePriceToBigDecimal.compareTo(MAX_PURCHASE_PRICE) > 0
                || purchasePriceToBigDecimal.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("Enter a purchase price between 0 and 99999999.99 with up to two decimals");
        }

        if (productDAO.increaseStock(productId, quantityToInt) != 1) {
            throw new BadRequestException("The selected product is no longer available");
        }

        stockSupplyDAO.save(new StockSupply(null, productId, supplier, quantityToInt, supplyDate, purchasePriceToBigDecimal));
    }
}
