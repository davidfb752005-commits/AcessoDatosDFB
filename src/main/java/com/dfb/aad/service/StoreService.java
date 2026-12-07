package com.dfb.aad.service;

import com.dfb.aad.model.Store;
import com.dfb.aad.repository.StoreRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StoreService {
    private final StoreRepository repository;

    public StoreService(StoreRepository repository) {
        this.repository = repository;
    }

    public Store createStore(Store store) { return repository.create(store); }
    public Store getStoreById(Integer id) { return repository.findById(id); }
    public List<Store> getAllStores() { return repository.findAll(); }
    public boolean updateStore(Store store) { return repository.update(store); }
    public boolean deleteStore(Integer id) { return repository.delete(id); }
}
