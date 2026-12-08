package sk.upjs.perfumestore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import sk.upjs.perfumestore.product.ProductService;
import sk.upjs.perfumestore.supply.StockSupplyService;
import sk.upjs.perfumestore.transaction.SaleTransactionService;

@Configuration
@EnableTransactionManagement(proxyTargetClass = true)
public class TransactionConfig {

    @Bean
    public JdbcTransactionManager transactionManager() {
        var dataSource = Factory.INSTANCE.getJdbcTemplate().getDataSource();
        return new JdbcTransactionManager(dataSource);
    }

    @Bean
    public SaleTransactionService saleTransactionService() {
        return new SaleTransactionService(
                Factory.INSTANCE.getSaleTransactionDao(),
                Factory.INSTANCE.getUserAccountDao(),
                Factory.INSTANCE.getCartDao(),
                Factory.INSTANCE.getProductDao()
                );
    }

    @Bean
    public StockSupplyService stockSupplyService() {
        return new StockSupplyService(
                Factory.INSTANCE.getStockSupplyDao(),
                Factory.INSTANCE.getProductDao()
        );
    }

    @Bean
    public ProductService productService() {
        return new ProductService(
                Factory.INSTANCE.getProductDao(),
                Factory.INSTANCE.getPriceHistoryDao(),
                Factory.INSTANCE.getProductImageDao()
        );
    }
}
