package com.example.product.controller;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.product.client.UserClient;
import com.example.product.exceptions.APIException;
import com.example.product.model.Category;
import com.example.product.model.Product;
import com.example.product.payload.ProductDTO;
import com.example.product.payload.UserResponse;
import com.example.product.services.ProductService;

public class ProductControllerTest {

    @InjectMocks
    private ProductController productController;

    @Mock
    private ProductService productService;

    @Mock
    private UserClient userClient;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testCreateProduct_Success() {
        ProductDTO dto = new ProductDTO();
        dto.setProductName("Test Product");
        dto.setCategoryId(1L);
        Product product = new Product();
        UserResponse user = new UserResponse(1L, "seller", "SELLER", "seller@example.com");

        when(userClient.getUser("seller")).thenReturn(ResponseEntity.ok(user));
        when(productService.addProduct(dto, 1L)).thenReturn(product);

        ResponseEntity<Product> response = productController.createProduct(dto, "seller");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(product, response.getBody());
    }

    @Test
    public void testCreateProduct_UserNotFound() {
        ProductDTO dto = new ProductDTO();
        when(userClient.getUser("unknown")).thenReturn(ResponseEntity.ok(null));

        assertThrows(APIException.class, () -> productController.createProduct(dto, "unknown"));
    }

    @Test
    public void testGetAllProducts() {
        Product product = new Product();
        when(productService.getAllProductsFiltered(null, null, null)).thenReturn(List.of(product));

        ResponseEntity<List<Product>> response = productController.getAllProducts(null, null, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    @Test
    public void testGetProductById_Found() {
        Product product = new Product();
        when(productService.getProductById(1L)).thenReturn(Optional.of(product));

        ResponseEntity<Product> response = productController.getProductById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(product, response.getBody());
    }

    @Test
    public void testUpdateProduct() {
        ProductDTO dto = new ProductDTO();
        Product updated = new Product();
        when(productService.updateProduct(1L, dto)).thenReturn(updated);

        ResponseEntity<Product> response = productController.updateProduct(1L, dto);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(updated, response.getBody());
    }

    @Test
    public void testDeleteProduct() {
        ResponseEntity<Void> response = productController.deleteProduct(1L);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(productService).deleteProduct(1L);
    }

    @Test
    public void testGetProductsBySeller() {
        Product product = new Product();
        when(productService.getProductsBySeller(1L)).thenReturn(List.of(product));

        ResponseEntity<List<Product>> response = productController.getProductsBySeller(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    @Test
    public void testAddCategory() {
        Category category = new Category();
        when(productService.addCategory(category)).thenReturn(category);

        ResponseEntity<Category> response = productController.addCategory(category);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(category, response.getBody());
    }

    @Test
    public void testUpdateCategory() {
        Category category = new Category();
        when(productService.updateCategory(1L, category)).thenReturn(category);

        ResponseEntity<Category> response = productController.updateCategory(1L, category);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(category, response.getBody());
    }

    @Test
    public void testDeleteCategory() {
        ResponseEntity<Void> response = productController.deleteCategory(1L);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(productService).deleteCategory(1L);
    }

    @Test
    public void testGetAllCategories() {
        Category category = new Category();
        when(productService.getAllCategories()).thenReturn(List.of(category));

        ResponseEntity<List<Category>> response = productController.getAllCategories();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
    }

    @Test
    public void testGetCategoryById() {
        Category category = new Category();
        when(productService.getCategoryById(1L)).thenReturn(category);

        ResponseEntity<Category> response = productController.getCategoryById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(category, response.getBody());
    }
    

    @Test
    public void testSearchProductPage() {
        Product product = new Product();
        List<Product> productList = List.of(product);
        Page<Product> productPage = new PageImpl<>(productList, PageRequest.of(0, 10), 1);

        when(productService.getPage(0, 10)).thenReturn(productPage);

        ResponseEntity<Map<String, Object>> response = productController.searchProduct(0, 10);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(1, ((List<?>) body.get("products")).size());
        assertEquals(0, body.get("currentPage"));
        assertEquals(1L, body.get("totalItems"));
        assertEquals(1, body.get("totalPages"));
        assertEquals(10, body.get("pageSize"));
    }
    
    @Test
    public void testSearchProduct_Found() {
        Product product = new Product();
        product.setProductName("Test Product");

        when(productService.searchproducts("Test")).thenReturn(List.of(product));

        ResponseEntity<List<Product>> response = productController.searchProduct("Test");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(1, response.getBody().size());
        assertEquals("Test Product", response.getBody().get(0).getProductName());
    }

    @Test
    public void testSearchProduct_NotFound() {
        when(productService.searchproducts("Unknown")).thenReturn(List.of());

        ResponseEntity<List<Product>> response = productController.searchProduct("Unknown");

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    }
}