package com.example.product.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.example.product.exceptions.ResourceNotFoundException;
import com.example.product.model.Category;
import com.example.product.model.Product;
import com.example.product.payload.ProductDTO;
import com.example.product.repository.CategoryRepository;
import com.example.product.repository.ProductRepository;

public class ProductServiceTest {

    @InjectMocks
    private ProductService productService;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testAddProduct_Success() {
        ProductDTO dto = new ProductDTO();
        dto.setCategoryId(1L);
        dto.setProductName("Test");
        Category category = new Category();
        Product product = new Product();

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        Product result = productService.addProduct(dto, 10L);
        assertNotNull(result);
    }

    @Test
    public void testGetAllProductsFiltered() {
        Product product = new Product();
        product.setPrice(100.0);
        product.setCategory(new Category());
        product.getCategory().setCategoryId(1L);

        when(productRepository.findAll()).thenReturn(List.of(product));

        List<Product> result = productService.getAllProductsFiltered(1L, 50.0, 150.0);
        assertEquals(1, result.size());
    }

    @Test
    public void testGetProductById() {
        Product product = new Product();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Optional<Product> result = productService.getProductById(1L);
        assertTrue(result.isPresent());
    }

    @Test
    public void testUpdateProduct_Success() {
        ProductDTO dto = new ProductDTO();
        dto.setCategoryId(1L);
        dto.setProductName("Updated");
        Category category = new Category();
        Product product = new Product();

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        Product result = productService.updateProduct(1L, dto);
        assertNotNull(result);
    }

    @Test
    public void testDeleteProduct_Success() {
        Product product = new Product();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        productService.deleteProduct(1L);
        verify(productRepository).delete(product);
    }

    @Test
    public void testGetProductsBySeller() {
        Product product = new Product();
        when(productRepository.findBySellerId(10L)).thenReturn(List.of(product));

        List<Product> result = productService.getProductsBySeller(10L);
        assertEquals(1, result.size());
    }

    @Test
    public void testAddCategory() {
        Category category = new Category();
        when(categoryRepository.save(category)).thenReturn(category);

        Category result = productService.addCategory(category);
        assertEquals(category, result);
    }

    @Test
    public void testUpdateCategory() {
        Category existing = new Category();
        Category updated = new Category();
        updated.setCategoryName("New Name");
        updated.setDescription("Updated");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(categoryRepository.save(existing)).thenReturn(existing);

        Category result = productService.updateCategory(1L, updated);
        assertEquals(existing, result);
    }

    @Test
    public void testDeleteCategory() {
        Category category = new Category();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        productService.deleteCategory(1L);
        verify(categoryRepository).delete(category);
    }
    @Test
    public void testGetProductsBySellerThrowsResourceNotFoundException() {
        Long sellerId = 999L;
        when(productRepository.findBySellerId(sellerId)).thenReturn(Collections.emptyList());

        assertThrows(ResourceNotFoundException.class, () -> {
            productService.getProductsBySeller(sellerId);
        });
    }

    @Test
    public void testGetAllCategories() {
        Category category = new Category();
        when(categoryRepository.findAll()).thenReturn(List.of(category));

        List<Category> result = productService.getAllCategories();
        assertEquals(1, result.size());
    }

    @Test
    public void testGetCategoryById() {
        Category category = new Category();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

        Category result = productService.getCategoryById(1L);
        assertEquals(category, result);
    }
    


    @Test
    public void testGetPage_Success() {
        Product product = new Product();
        List<Product> productList = List.of(product);
        Page<Product> productPage = new PageImpl<>(productList);

        when(productRepository.findAll(PageRequest.of(0, 10))).thenReturn(productPage);

        Page<Product> result = productService.getPage(0, 10);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
    }
    
    @Test
    public void testSearchproducts() {
        Product product = new Product();
        product.setProductName("Test Product");

        List<Product> productList = List.of(product);

        when(productRepository.searchProduct("Test")).thenReturn(productList);

        List<Product> result = productService.searchproducts("Test");

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Test Product", result.get(0).getProductName());
    }
}