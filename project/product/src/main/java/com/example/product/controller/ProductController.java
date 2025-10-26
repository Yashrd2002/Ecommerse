package com.example.product.controller;

import com.example.product.client.UserClient;
import com.example.product.exceptions.ResourceNotFoundException;
import com.example.product.model.Product;
import com.example.product.payload.ProductDTO;
import com.example.product.services.ProductService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductService productService;

    @Autowired
    private UserClient userClient;

    @PostMapping("/seller/add")
    public ResponseEntity<Product> createProduct(@Valid @RequestBody ProductDTO product,
                                                 @RequestHeader("X-User-Id") Long userId) {
        Product created = productService.addProduct(product, userId);
        return ResponseEntity.ok(created);
    }

    @GetMapping("/public/view")
    public ResponseEntity<List<ProductDTO>> getAllProducts(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Double minPrice) {

        List<ProductDTO> products = productService.getAllProductsFiltered(categoryId, minPrice, maxPrice);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/public/view/{productId}")
    public ResponseEntity<ProductDTO> getProductById(@PathVariable Long productId) {
        return productService.getProductById(productId)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
    }

    @GetMapping("/public/search")
    public ResponseEntity<List<ProductDTO>> searchProduct(@RequestParam String product) {
        List<ProductDTO> products = productService.searchProducts(product);
        if (products.isEmpty()) return new ResponseEntity<>(HttpStatus.NO_CONTENT);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/public/page")
    public ResponseEntity<Map<String, Object>> getPaginatedProducts(
            @RequestParam Integer page, 
            @RequestParam Integer size) {

        Page<ProductDTO> productsPage = productService.getPage(page, size);

        Map<String, Object> response = new HashMap<>();
        response.put("products", productsPage.getContent());
        response.put("currentPage", productsPage.getNumber());
        response.put("totalItems", productsPage.getTotalElements());
        response.put("totalPages", productsPage.getTotalPages());
        response.put("pageSize", productsPage.getSize());

        return new ResponseEntity<>(response, HttpStatus.OK);
    }


    @PutMapping("/seller/update/{productId}")
    public ResponseEntity<Product> updateProduct(@PathVariable Long productId,
                                                 @Valid @RequestBody ProductDTO product) {
        Product updated = productService.updateProduct(productId, product);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/seller/delete/{productId}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long productId) {
        productService.deleteProduct(productId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/{sellerId}")
    public ResponseEntity<List<ProductDTO>> getProductsBySeller(@PathVariable Long sellerId) {
        List<ProductDTO> products = productService.getProductsBySeller(sellerId);
        return ResponseEntity.ok(products);
    }
}
