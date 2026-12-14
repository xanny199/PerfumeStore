package sk.upjs.perfumestore.supply;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;

import java.sql.PreparedStatement;
import java.sql.Statement;

public class JdbcStockSupplyDAO implements StockSupplyDAO {

    private final JdbcTemplate jdbcTemplate;

    public JdbcStockSupplyDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public StockSupply save(StockSupply stockSupply) {
        if(stockSupply == null){
            throw new NullPointerException("StockSupply cannot be null");
        }
        if(stockSupply.id() != null){
            throw new IllegalArgumentException("New record cannot already have an ID");
        }
        if(stockSupply.quantityAdded() <= 0){
            throw new IllegalArgumentException("QuantityAdded cannot be less than 0");
        }
        String sql = "INSERT INTO stock_supply(product_id,supplier_name,quantity_added,supply_date,purchase_price) VALUES(?,?,?,?,?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, stockSupply.productId());
            ps.setString(2, stockSupply.supplierName());
            ps.setInt(3, stockSupply.quantityAdded());
            ps.setObject(4, stockSupply.supplyDate());
            ps.setBigDecimal(5, stockSupply.purchasePrice());
            return ps;
        }, keyHolder);
        Number key = (Number) keyHolder.getKeys().get("id");
        return stockSupply.withId(key.longValue());
    }
}
