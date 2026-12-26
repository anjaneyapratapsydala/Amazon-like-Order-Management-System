package com.amazonclone.order_management.controller;

import com.amazonclone.order_management.dto.CreateProductRequest;
import com.amazonclone.order_management.dto.ProductResponse;
import com.amazonclone.order_management.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(
            @Valid @RequestBody CreateProductRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(productService.createProduct(request));
    }

    @GetMapping
    public ResponseEntity<List<ProductResponse>>
    getAllProducts() {

        return ResponseEntity.ok(
                productService.getAllProducts()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                productService.getProduct(id)
        );
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<ProductResponse>> createProducts(
            @RequestBody @NotEmpty(message = "product list cannot be empty") List<@Valid CreateProductRequest> requests){
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(productService.createProducts(requests));
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAllProducts(){
        productService.deleteAllProducts();
        return ResponseEntity.noContent().build();
    }
}