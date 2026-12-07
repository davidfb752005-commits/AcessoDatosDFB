
package com.dfb.aad.service;

import com.dfb.aad.model.Product;
import com.dfb.aad.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductService {

 private final ProductRepository repo;

 public ProductService(ProductRepository r) {
  repo = r;
 }

 public Product createProduct(Product p) {
  if (p.price() == null || p.price().signum() <= 0) {
   throw new IllegalArgumentException(
           "El precio debe ser mayor que cero"
   );
  }

  return repo.create(p);
 }

 public Product getProductById(Integer id) {
  return repo.findById(id);
 }

 public List<Product> getAllProducts() {
  return repo.findAll();
 }

 public boolean updateProduct(Product p) {
  if (p.price() == null || p.price().signum() <= 0) {
   throw new IllegalArgumentException(
           "El precio debe ser mayor que cero"
   );
  }

  return repo.update(p);
 }

 public boolean deleteProduct(Integer id) {
  return repo.delete(id);
 }
}
