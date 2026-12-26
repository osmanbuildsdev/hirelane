package com.hireperch.support;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** Full application context against a real PostgreSQL in Docker. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Tag("integration")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      // Tests register many users from one address.
      "hireperch.rate-limit.enabled=false",
      "hireperch.storage.path=build/test-uploads"
    })
@Import(PostgresContainerConfig.class)
public @interface IntegrationTest {}
