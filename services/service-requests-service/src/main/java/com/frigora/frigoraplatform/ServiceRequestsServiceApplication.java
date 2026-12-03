package com.frigora.frigoraplatform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableJpaAuditing
@SpringBootApplication
public class ServiceRequestsServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(ServiceRequestsServiceApplication.class, args);
    }
}
