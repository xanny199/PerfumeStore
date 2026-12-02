package sk.upjs.perfumestore;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import lombok.Getter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

public enum TestFactory {
    INSTANCE;

    private final PostgreSQLContainer postgres;
    @Getter
    private final HikariDataSource dataSource;
    @Getter
    private final JdbcTemplate jdbcTemplate;

    TestFactory() {
        postgres = new PostgreSQLContainer("postgres:15")
                .withDatabaseName("perfumestore_test")
                .withCopyFileToContainer(
                        MountableFile.forHostPath("sql/init.sql", 0644),
                        "/docker-entrypoint-initdb.d/init.sql"
                );

        postgres.start();

        try {
            var config = new HikariConfig();
            config.setJdbcUrl(postgres.getJdbcUrl());
            config.setUsername(postgres.getUsername());
            config.setPassword(postgres.getPassword());

            dataSource = new HikariDataSource(config);
            jdbcTemplate = new JdbcTemplate(dataSource);
        } catch (RuntimeException exception) {
            postgres.stop();
            throw exception;
        }
    }

    private void stop() {
        try {
            dataSource.close();
        } finally {
            postgres.stop();
        }
    }

}
