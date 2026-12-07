package sk.upjs.perfumestore.supply;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ProductPriceChange(
   String name,
   String brand,
   Integer volume,
   BigDecimal oldPrice,
   BigDecimal newPrice,
   OffsetDateTime changedAt
) {}
