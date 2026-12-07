package ru.laba.main.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.laba.main.entity.Product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByName(String name);

    List<Product> findByCategory(String category);

    List<Product> findByPrice(BigDecimal price);

    List<Product> findByCreatedAt(LocalDateTime createdAt);
}
