package ru.laba.main.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.laba.main.entity.Review;

import java.time.LocalDateTime;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByAuthor(String author);

    List<Review> findByText(String text);

    List<Review> findByCreatedAt(LocalDateTime createdAt);

    List<Review> findByProductId(Long productId);
}
