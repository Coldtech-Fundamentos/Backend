package com.frigora.frigoraplatform.acceptance;

import io.cucumber.spring.CucumberContextConfiguration;

import org.springframework.boot.test.context.SpringBootTest;

@CucumberContextConfiguration
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "server.address=127.0.0.1",
            "spring.datasource.url=jdbc:h2:mem:assets_acceptance;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
            "spring.datasource.driver-class-name=org.h2.Driver",
            "spring.datasource.username=sa",
            "spring.datasource.password=",
            "assets.jwt.secret=" + AssetsAcceptanceConfiguration.JWT_FIXTURE
        })
public class AssetsAcceptanceConfiguration {
    static final String JWT_FIXTURE = "cucumber-assets-local-test-fixture-only";
}
