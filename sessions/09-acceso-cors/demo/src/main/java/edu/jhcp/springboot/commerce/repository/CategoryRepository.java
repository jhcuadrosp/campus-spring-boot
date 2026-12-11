package edu.jhcp.springboot.commerce.repository;

import edu.jhcp.springboot.commerce.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data proporciona findAll y findById sin implementar esta interfaz.
public interface CategoryRepository extends JpaRepository<Category, Long> {
}
