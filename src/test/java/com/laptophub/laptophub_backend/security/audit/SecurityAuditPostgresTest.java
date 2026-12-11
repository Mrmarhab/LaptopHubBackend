package com.laptophub.laptophub_backend.security.audit;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityEventType.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityAuditReason.*;

/** Uses only a disposable Docker PostgreSQL, never application.properties. */
class SecurityAuditPostgresTest {
    private static PostgreSQLContainer postgres;
    private static AnnotationConfigApplicationContext context;
    private static SecurityAuditService service;
    private static SecurityAuditWriter writer;
    private static TransactionTemplate transaction;
    private static JdbcTemplate jdbc;

    @BeforeAll static void start() {
        postgres = new PostgreSQLContainer("postgres:17-alpine");
        postgres.start();
        context = new AnnotationConfigApplicationContext(TestConfig.class);
        service = context.getBean(SecurityAuditService.class);
        writer = context.getBean(SecurityAuditWriter.class);
        transaction = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        jdbc = new JdbcTemplate(context.getBean(DataSource.class));
    }
    @AfterAll static void stop() {
        try { if (context != null) context.close(); }
        finally { if (postgres != null) postgres.stop(); }
    }
    private long count(UUID account, SecurityEventType type) {
        return jdbc.queryForObject("SELECT count(*) FROM laptophub.security_audit_events WHERE user_account_id = ? AND event_type = ?",
                Long.class, account, type.name());
    }
    @Test void storesEventInRealPostgresql() {
        var id = UUID.randomUUID();
        service.record(LOGIN_SUCCESS,id,COMPLETED);
        assertEquals(1,count(id,LOGIN_SUCCESS));
    }
    @Test void storesSuccessOnlyAfterCommit() {
        var id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            service.record(PASSWORD_RESET_SUCCESS,id,COMPLETED);
            assertEquals(0,count(id,PASSWORD_RESET_SUCCESS));
        });
        assertEquals(1,count(id,PASSWORD_RESET_SUCCESS));
    }
    @Test void dropsSuccessOnRollback() {
        var id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            service.record(PASSWORD_RESET_SUCCESS,id,COMPLETED);
            status.setRollbackOnly();
        });
        assertEquals(0,count(id,PASSWORD_RESET_SUCCESS));
    }
    @Test void failureSurvivesRollback() {
        var id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            service.record(LOGIN_FAILURE,id,INVALID_CREDENTIALS);
            status.setRollbackOnly();
        });
        assertEquals(1,count(id,LOGIN_FAILURE));
    }
    @Test void deniedEventSurvivesRollback() {
        var id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            service.record(REFRESH_TOKEN_REUSE,id,TOKEN_REUSE_DETECTED);
            status.setRollbackOnly();
        });
        assertEquals(1,count(id,REFRESH_TOKEN_REUSE));
    }
    @Test void writerUsesIndependentTransaction() {
        var id = UUID.randomUUID();
        transaction.executeWithoutResult(status -> {
            writer.write(SecurityAuditEvent.create(LOGIN_FAILURE,id,INVALID_CREDENTIALS,
                    new SecurityAuditContext(null,null), Instant.now()));
            status.setRollbackOnly();
        });
        assertEquals(1,count(id,LOGIN_FAILURE));
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = SecurityAuditEventRepository.class)
    static class TestConfig {
        @Bean DataSource dataSource() {
            var ds = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
            ds.setDriverClassName("org.postgresql.Driver");
            new JdbcTemplate(ds).execute("CREATE SCHEMA laptophub");
            new ResourceDatabasePopulator(new ClassPathResource("db/migration/V7__create_security_audit_events.sql")).execute(ds);
            return ds;
        }
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(ds);
            factory.setPackagesToScan(SecurityAuditEvent.class.getPackageName());
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "validate", "hibernate.jdbc.time_zone", "UTC"));
            return factory;
        }
        @Bean PlatformTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }
        @Bean SecurityAuditWriter securityAuditWriter(SecurityAuditEventRepository repository) {
            return new SecurityAuditWriter(repository);
        }
        @Bean SecurityAuditService securityAuditService(SecurityAuditWriter writer) {
            return new SecurityAuditService(writer, false);
        }
    }
}
