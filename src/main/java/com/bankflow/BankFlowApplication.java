package com.bankflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling   // Enables @Scheduled for interest calculation jobs
public class BankFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(BankFlowApplication.class, args);
        System.out.println("=================================");
        System.out.println("  BankFlow API is running!");
        System.out.println("  Swagger: http://localhost:8080/swagger-ui.html");
        System.out.println("=================================");
    }
}
