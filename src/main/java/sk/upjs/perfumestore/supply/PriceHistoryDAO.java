package sk.upjs.perfumestore.supply;

import java.time.OffsetDateTime;
import java.util.List;

public interface PriceHistoryDAO {

    PriceHistory save(PriceHistory priceHistory);

    List<ProductPriceChange> findProductPriceChanges(OffsetDateTime start, OffsetDateTime end);
}
