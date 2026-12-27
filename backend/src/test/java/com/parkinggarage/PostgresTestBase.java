package com.parkinggarage;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Runs the Spring tests against a real PostgreSQL.
 *
 * <p>This application's correctness rests on database behaviour — unique constraints that
 * ignore nulls, and {@code SELECT ... FOR UPDATE} — so testing it against a different engine
 * than production would leave exactly the interesting part unverified.
 *
 * <p>One container is shared by every test class and torn down when the JVM exits.
 */
public abstract class PostgresTestBase {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
