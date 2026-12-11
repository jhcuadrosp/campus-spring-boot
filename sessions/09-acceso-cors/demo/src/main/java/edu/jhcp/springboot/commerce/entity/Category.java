package edu.jhcp.springboot.commerce.entity;

import jakarta.persistence.*;

@Entity // Una entidad representa datos persistentes; no es un @Service de Spring.
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // AUTO_INCREMENT en MySQL.
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    protected Category() {
        // JPA necesita un constructor sin argumentos para reconstruir filas como objetos.
    }

    public Category(String name) {
        this.name = name;
    }

    public Long getId() { return id; }
    public String getName() { return name; }

    public void setName(String name) { this.name = name; }

    // Sin List<Product>: la relación se navega únicamente desde Product.
}
