package ru.laba.main.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.laba.main.entity.Product;
import ru.laba.main.entity.Review;
import ru.laba.main.repository.ProductRepository;
import ru.laba.main.repository.ReviewRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;

    @Transactional
    public Review createReview(Review review) {
        review.setId(null);
        review.setProduct(resolveProduct(review.getProduct()));
        return reviewRepository.save(review);
    }

    @Transactional(readOnly = true)
    public Review getReviewById(Long id) {
        return reviewRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Review not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<Review> getAllReviews() {
        return reviewRepository.findAll();
    }

    @Transactional
    public Review updateReview(Long id, Review review) {
        Review existing = getReviewById(id);
        existing.setText(review.getText());
        existing.setAuthor(review.getAuthor());
        existing.setProduct(resolveProduct(review.getProduct()));
        return reviewRepository.save(existing);
    }

    @Transactional
    public void deleteReview(Long id) {
        if (!reviewRepository.existsById(id)) {
            throw new RuntimeException("Review not found: " + id);
        }
        reviewRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Review> getReviewsByAuthor(String author) {
        return reviewRepository.findByAuthor(author);
    }

    @Transactional(readOnly = true)
    public List<Review> getReviewsByText(String text) {
        return reviewRepository.findByText(text);
    }

    @Transactional(readOnly = true)
    public List<Review> getReviewsByCreatedAt(LocalDateTime createdAt) {
        return reviewRepository.findByCreatedAt(createdAt);
    }

    @Transactional(readOnly = true)
    public List<Review> getReviewsByProductId(Long productId) {
        return reviewRepository.findByProductId(productId);
    }

    private Product resolveProduct(Product product) {
        if (product == null || product.getId() == null) {
            return null;
        }
        return productRepository.findById(product.getId())
                .orElseThrow(() -> new RuntimeException("Product not found: " + product.getId()));
    }
}
