package com.dfb.aad.service;

import com.dfb.aad.model.Product;
import com.dfb.aad.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public Product createProduct(Product product) {
        if (product.price() == null || product.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero");
        }
        return repository.create(product);
    }

    public Product getProductById(Integer id) { return repository.findById(id); }
    public List<Product> getAllProducts() { return repository.findAll(); }
    public boolean updateProduct(Product product) {
        if (product.price() == null || product.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero");
        }
        return repository.update(product);
    }
    public boolean deleteProduct(Integer id) { return repository.delete(id); }
}
