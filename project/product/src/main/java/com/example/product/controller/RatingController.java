package com.example.product.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.product.model.Rating;
import com.example.product.services.RatingService;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/products")
public class RatingController {

    @Autowired
    private RatingService ratingService;

    @PostMapping("/user/rate/{productId}")
    public ResponseEntity<Rating> addRating(@PathVariable Long productId,
                                            @RequestHeader("X-User-Id") Long userId,
                                            @RequestBody Map<String, Object> payload) {
        Double ratingValue = Double.valueOf(payload.get("ratingValue").toString());
        String review = (String) payload.getOrDefault("review", "");

        Rating rating = ratingService.addRating(productId, userId, ratingValue, review);
        return ResponseEntity.ok(rating);
    }

    @GetMapping("/public/ratings/{productId}")
    public ResponseEntity<List<Rating>> getRatings(@PathVariable Long productId) {
        return ResponseEntity.ok(ratingService.getRatingsForProduct(productId));
    }
}
