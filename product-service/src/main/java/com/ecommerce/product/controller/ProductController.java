package com.ecommerce.product.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private List<String> products = new ArrayList<>(Arrays.asList("Product 1", "Product 2", "Product 3"));

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCT_READ')")
    public List<String> getProducts() {
        return products;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PRODUCT_CREATE')")
    public String createProduct(@RequestBody String product) {
        products.add(product);
        return "Product created successfully";
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCT_DELETE')")
    public String deleteProduct(@PathVariable int id) {
        if (id > 0 && id <= products.size()) {
            products.remove(id - 1);
            return "Product deleted successfully";
        }
        return "Product not found";
    }
}
