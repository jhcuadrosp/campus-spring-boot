package edu.jhcp.springboot.commerce;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        // No insertamos datos al arrancar: reutilizamos commerce_s03, preparada en la sesión 03.
        SpringApplication.run(DemoApplication.class, args);
    }
}
