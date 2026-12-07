package sk.upjs.perfumestore.transaction;

import java.math.BigDecimal;

public record ProductSalesStat(
    Long productId,
    String name,
    String brand,
    Integer volume,
    Integer soldQuantity,
    BigDecimal revenue
){}
