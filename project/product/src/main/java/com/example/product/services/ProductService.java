package com.example.product.services;

import com.example.product.client.InventoryClient;
import com.example.product.exceptions.ResourceNotFoundException;
import com.example.product.model.Category;
import com.example.product.model.Product;
import com.example.product.payload.ProductDTO;
import com.example.product.repository.CategoryRepository;
import com.example.product.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ProductService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private InventoryClient inventoryClient;
    
    public Product addProduct(ProductDTO productDTO, Long userId) {
        Category category = categoryRepository.findById(productDTO.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", productDTO.getCategoryId()));

        Product product = new Product();
        product.setProductName(productDTO.getProductName());
        product.setImage(productDTO.getImage());
        product.setDescription(productDTO.getDescription());
        product.setQuantity(productDTO.getQuantity());
        product.setPrice(productDTO.getPrice());
        product.setDiscount(productDTO.getDiscount());
        product.setSpecialPrice(productDTO.getSpecialPrice());
        product.setCategory(category);
        product.setSellerId(userId);

        return productRepository.save(product);
    }

    // 🆕 Helper to calculate and map DTO
    private ProductDTO mapToDTO(Product product) {
        ProductDTO dto = new ProductDTO();
        dto.setProductId(product.getProductId());
        dto.setProductName(product.getProductName());
        dto.setImage(product.getImage());
        dto.setDescription(product.getDescription());
        dto.setQuantity(product.getQuantity());
        dto.setPrice(product.getPrice());
        dto.setDiscount(product.getDiscount());
        dto.setSpecialPrice(product.getSpecialPrice());
        dto.setCategoryId(product.getCategory().getCategoryId());
        dto.setCategoryName(product.getCategory().getCategoryName());
        dto.setSellerId(product.getSellerId());
        // Compute average rating safely
        if (product.getRatings() != null && !product.getRatings().isEmpty()) {
            double avg = product.getRatings().stream()
                    .mapToDouble(r -> r.getRatingValue())
                    .average()
                    .orElse(0.0);
            dto.setAverageRating(avg);
        } else {
            dto.setAverageRating(0.0);
        }

        // 🆕 Fetch stock from Inventory Service
        try {
            dto.setStock(inventoryClient.checkStock(product.getProductId()).getQuantityAvailable());
        } catch (Exception e) {
            dto.setStock(0); // default to 0 if Inventory service is down
        }

        return dto;
    }


    public List<ProductDTO> getAllProductsFiltered(Long categoryId, Double minPrice, Double maxPrice) {
        return productRepository.findAll().stream()
                .filter(p -> categoryId == null || p.getCategory().getCategoryId().equals(categoryId))
                .filter(p -> minPrice == null || p.getPrice() >= minPrice)
                .filter(p -> maxPrice == null || p.getPrice() <= maxPrice)
                .map(this::mapToDTO)
                .toList();
    }

    public Optional<ProductDTO> getProductById(Long productId) {
        return productRepository.findById(productId).map(this::mapToDTO);
    }

    public Product updateProduct(Long productId, ProductDTO updatedProduct) {
        Category category = categoryRepository.findById(updatedProduct.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", "categoryId", updatedProduct.getCategoryId()));

        return productRepository.findById(productId).map(product -> {
            product.setProductName(updatedProduct.getProductName());
            product.setImage(updatedProduct.getImage());
            product.setDescription(updatedProduct.getDescription());
            product.setQuantity(updatedProduct.getQuantity());
            product.setPrice(updatedProduct.getPrice());
            product.setDiscount(updatedProduct.getDiscount());
            product.setSpecialPrice(updatedProduct.getSpecialPrice());
            product.setCategory(category);
            return productRepository.save(product);
        }).orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
    }

    public void deleteProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "productId", productId));
        productRepository.delete(product);
    }

    public List<ProductDTO> getProductsBySeller(Long sellerId) {
        List<Product> products = productRepository.findBySellerId(sellerId);
        if (products.isEmpty()) {
            throw new ResourceNotFoundException("Product", "sellerId", sellerId);
        }
        return products.stream().map(this::mapToDTO).toList();
    }

    public List<ProductDTO> searchProducts(String product) {
        return productRepository.searchProduct(product).stream()
                .map(this::mapToDTO)
                .toList();
    }

    public Page<ProductDTO> getPage(Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Product> productsPage = productRepository.findAll(pageable);

        // Map each Product to ProductDTO (with stock)
        List<ProductDTO> dtoList = productsPage.getContent().stream()
                .map(this::mapToDTO) // mapToDTO now includes stock
                .toList();

        return new PageImpl<>(dtoList, pageable, productsPage.getTotalElements());
    }

}
