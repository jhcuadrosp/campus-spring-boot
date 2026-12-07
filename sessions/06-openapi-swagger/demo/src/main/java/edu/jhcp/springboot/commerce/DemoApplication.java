package edu.jhcp.springboot.commerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        // No insertamos datos al arrancar: se cargan manualmente desde database/data.sql.
        SpringApplication.run(DemoApplication.class, args);
    }
}
