package com.botmg3002.canteen;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.open-in-view=false",
        "spring.sql.init.mode=always",
        "spring.jpa.defer-datasource-initialization=false",
        "app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "app.jwt.issuer=canteen-app-test",
        "app.jwt.access-token-ttl=PT1H",
        "app.timezone=UTC"
})
class PostgresSchemaIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19-alpine");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void orderPublicIdUsesNativeUuidV7() {
        UUID publicId = jdbcTemplate.queryForObject(
                "SELECT public_id FROM orders LIMIT 1", UUID.class);
        assertNotNull(publicId);
        assertEquals(7, publicId.version());
    }

    @Test
    void usersEmailIsCaseInsensitivelyUnique() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "INSERT INTO users (email, password, role) VALUES (?, ?, ?)",
                "JOHN.DOE@EXAMPLE.COM", "hash", "CUSTOMER"));
    }

    @Test
    void roleCompositeFkRejectsCustomerProfileForStaffUser() {
        Long staffUserId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE role = 'CANTEEN_STAFF' LIMIT 1", Long.class);
        assertNotNull(staffUserId);
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "INSERT INTO customer (user_id, role, name, phone) VALUES (?, 'CUSTOMER', 'Bad Profile', 9000000001)",
                staffUserId));
    }

    @Test
    void cartItemRejectsDuplicateNullSubItemRows() {
        Long customerId = jdbcTemplate.queryForObject(
                "SELECT customer_id FROM cart_item WHERE sub_item_type_id IS NULL LIMIT 1", Long.class);
        Long itemId = jdbcTemplate.queryForObject(
                "SELECT item_id FROM cart_item WHERE customer_id = ? AND sub_item_type_id IS NULL LIMIT 1",
                Long.class, customerId);
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "INSERT INTO cart_item (customer_id, item_id, sub_item_type_id, quantity) VALUES (?, ?, NULL, 1)",
                customerId, itemId));
    }

    @Test
    void ordersIdempotencyAllowsMultipleNullsButRejectsDuplicateNonNull() {
        Long customerId = jdbcTemplate.queryForObject("SELECT user_id FROM customer LIMIT 1", Long.class);
        Long canteenId = jdbcTemplate.queryForObject("SELECT id FROM canteen LIMIT 1", Long.class);

        jdbcTemplate.update(
                "INSERT INTO orders (customer_id, canteen_id, item_count, total, status, idempotency_key) VALUES (?, ?, 1, ?, 'CREATED', NULL)",
                customerId, canteenId, new BigDecimal("10.00"));
        jdbcTemplate.update(
                "INSERT INTO orders (customer_id, canteen_id, item_count, total, status, idempotency_key) VALUES (?, ?, 1, ?, 'CREATED', NULL)",
                customerId, canteenId, new BigDecimal("10.00"));

        jdbcTemplate.update(
                "INSERT INTO orders (customer_id, canteen_id, item_count, total, status, idempotency_key) VALUES (?, ?, 1, ?, 'CREATED', 'dup-key')",
                customerId, canteenId, new BigDecimal("10.00"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "INSERT INTO orders (customer_id, canteen_id, item_count, total, status, idempotency_key) VALUES (?, ?, 1, ?, 'CREATED', 'dup-key')",
                customerId, canteenId, new BigDecimal("10.00")));
    }
}
