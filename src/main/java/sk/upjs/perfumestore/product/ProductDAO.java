package sk.upjs.perfumestore.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductDAO {

    List<Product> findAll();

    Optional<Product> findById(Long id);

    Product save(Product product);

    int increaseStock (Long productId, Integer quantity);

    List<Product> findAllAvailable();

    Boolean deleteById(Long id);

    void updatePrice(Long id, BigDecimal newPrice);

    void changeAvailability(Long id, Boolean newAvailability);

    boolean existByNameVolumeAndYear(String name, Integer volume, Integer year);

    List<Product> findByNote(FragranceNote note);
}
