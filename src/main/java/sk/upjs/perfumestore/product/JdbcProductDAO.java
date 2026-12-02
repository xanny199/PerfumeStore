package sk.upjs.perfumestore.product;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.lang.Nullable;
import sk.upjs.perfumestore.exception.NotFoundException;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;

public class JdbcProductDAO implements ProductDAO {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Product> rowMapper = new RowMapper<Product>() {

        @Nullable
        @Override
        public Product mapRow(ResultSet rs, int rowNum) throws SQLException {
            String targetAudience = rs.getString("target_audience");
            return new Product(
                    rs.getLong("id"),
                    rs.getString("name"),
                    rs.getString("brand"),
                    Product.CategoryType.valueOf(rs.getString("category_type")),
                    targetAudience == null ? null : Product.TargetAudience.valueOf(targetAudience),
                    rs.getString("description"),
                    rs.getInt("volume_ml"),
                    rs.getBigDecimal("price"),
                    rs.getInt("release_year"),
                    rs.getInt("current_stock"),
                    rs.getBoolean("is_available")
            );
        }
    };

    public JdbcProductDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Product> findAll() {
        String sql = """
                    SELECT\s
                     id,
                     name,
                     brand,
                     category_type,
                     description,
                     target_audience,
                     volume_ml,
                     price,
                     release_year,
                     current_stock,
                     is_available
                     FROM product
                     ORDER BY id       \s
               \s""";

        return jdbcTemplate.query(sql, this.rowMapper);
    }

    @Override
    public List<Product> findAllAvailable() {
        String sql = """
                    SELECT\s
                     id,
                     name,
                     brand,
                     category_type,
                     description,
                     target_audience,
                     volume_ml,
                     price,
                     release_year,
                     current_stock,
                     is_available
                     FROM product
                     WHERE is_available = TRUE AND current_stock > 0
                     ORDER BY id       \s
               \s""";

        return jdbcTemplate.query(sql, this.rowMapper);
    }

    @Override
    public Optional<Product> findById(Long id) {
        String sql = """
                    SELECT\s
                     id,
                     name,
                     brand,
                     category_type,
                     description,
                     target_audience,
                     volume_ml,
                     price,
                     release_year,
                     current_stock,
                     is_available
                     FROM product
                     WHERE id = ?
               \s""";

        List<Product> products = jdbcTemplate.query(sql, this.rowMapper, id);

        return products.stream().findFirst();
    }

    @Override
    public Product save(Product product) {
        if(product == null) {
            throw new NullPointerException("Product cannot be null");
        }
        if(product.id() != null){
            throw new NullPointerException("New product cannot already have an ID");
        }

        String sql = "INSERT INTO product(name,brand,category_type,target_audience,description,volume_ml,price,release_year,current_stock,is_available) VALUES (?,?,CAST(? AS category_type),CAST(? AS target_audience),?,?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, product.name());
            ps.setString(2, product.brand());
            ps.setString(3, product.categoryType().name());
            ps.setString(4, product.targetAudience() == null ? null : product.targetAudience().name());
            ps.setString(5, product.description());
            ps.setInt(6, product.volumeML());
            ps.setBigDecimal(7, product.price());
            ps.setInt(8, product.releaseYear());
            ps.setInt(9, product.currentStock());
            ps.setBoolean(10, product.isAvailable());
            return ps;
        }, keyHolder);
        long newProductId = ((Number) Objects.requireNonNull(keyHolder.getKeys()).get("id")).longValue();
        return product.withId(newProductId);
    }

    @Override
    public int increaseStock(Long productId, Integer quantity) {
        String sql = """
                UPDATE product
                SET current_stock = current_stock + ?
                WHERE id = ?
                """;

        return jdbcTemplate.update(sql, quantity, productId);
    }

    @Override
    public Boolean deleteById(Long id) {
        if(id == null || id <= 0) {
            throw new IllegalArgumentException("id must be greater than zero");
        }
        String deleteProductSql = "DELETE FROM product WHERE id = ?";
        int rowAffected = jdbcTemplate.update(deleteProductSql, id);

        return rowAffected > 0;
    }

    @Override
    public void updatePrice(Long id, BigDecimal newPrice) {
        if(id == null || id <= 0) {
            throw new IllegalArgumentException("id must be greater than zero");
        }
        if(newPrice == null || newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("new price must be greater than zero");
        }

        String sql = "UPDATE product SET price = ? WHERE id = ?";
        int rowsUpdated = jdbcTemplate.update(sql, newPrice, id);
        if(rowsUpdated == 0) {
            throw new NotFoundException("product not found");
        }
    }

    @Override
    public void changeAvailability(Long id, Boolean newAvailability) {
        if(id == null || id <= 0) {
            throw new IllegalArgumentException("id must be greater than zero");
        }
        String sql = "UPDATE product SET is_available = ? WHERE id = ?";
        int rowsUpdated = jdbcTemplate.update(sql, newAvailability, id);
        if(rowsUpdated == 0) {
            throw new NotFoundException("product not found");
        }
    }

    @Override
    public boolean existByNameVolumeAndYear(String newProductName, Integer volume, Integer year){
        String sql = """
                SELECT EXISTS(
                    SELECT 1
                     FROM product
                     WHERE LOWER(TRIM(name)) = ?
                        AND volume_ml = ?
                        AND release_year = ?
                )
                """;
        return jdbcTemplate.queryForObject(sql, Boolean.class, newProductName, volume, year);
    }
}
