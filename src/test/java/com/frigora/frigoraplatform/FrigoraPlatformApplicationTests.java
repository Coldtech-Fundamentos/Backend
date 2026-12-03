package com.frigora.frigoraplatform;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:monolith;MODE=MySQL",
            "spring.datasource.username=sa",
            "spring.datasource.password=",
            "spring.datasource.driver-class-name=org.h2.Driver",
            "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
            "spring.jpa.hibernate.ddl-auto=create-drop",
            "authorization.jwt.secret=monolith-context-test-fixture-only-32-bytes"
        })
class FrigoraPlatformApplicationTests {

    @Test
    void contextLoads() {}
}
