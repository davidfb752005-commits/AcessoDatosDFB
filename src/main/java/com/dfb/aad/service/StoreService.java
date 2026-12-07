
package com.dfb.aad.service;

import com.dfb.aad.model.Store;
import com.dfb.aad.repository.StoreRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StoreService {

 private final StoreRepository repo;

 public StoreService(StoreRepository r) {
  repo = r;
 }

 public Store createStore(Store s) {
  return repo.create(s);
 }

 public Store getStoreById(Integer id) {
  return repo.findById(id);
 }

 public List<Store> getAllStores() {
  return repo.findAll();
 }

 public boolean updateStore(Store s) {
  return repo.update(s);
 }

 public boolean deleteStore(Integer id) {
  return repo.delete(id);
 }
}
