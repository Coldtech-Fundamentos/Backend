package com.frigora.frigoraplatform;

import com.frigora.frigoraplatform.shared.infrastructure.documentation.openapi.configuration.OpenApiConfiguration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication(scanBasePackages = "com.frigora.frigoraplatform.iam")
@Import(OpenApiConfiguration.class)
@EnableJpaAuditing
public class IamServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(IamServiceApplication.class, args);
    }
}
