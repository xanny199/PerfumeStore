package sk.upjs.perfumestore.user;

import java.util.List;
import java.util.Optional;

public interface DeliveryAddressDAO {

    Optional<DeliveryAddress> findById(Long id);

    List<DeliveryAddress> findByUserId(Long userId);

    DeliveryAddress create(DeliveryAddress deliveryAddress);

    boolean isUsedInSaleTransaction(Long id);

    void detachFromUser(Long id);

    void delete(DeliveryAddress deliveryAddress);
}
