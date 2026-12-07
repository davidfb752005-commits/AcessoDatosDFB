package com.dfb.aad.service;

import com.dfb.aad.model.Product;
import com.dfb.aad.model.Sale;
import com.dfb.aad.model.SaleDetail;
import com.dfb.aad.model.Store;
import com.dfb.aad.repository.ProductRepository;
import com.dfb.aad.repository.SaleRepository;
import com.dfb.aad.repository.StoreRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("Suite 2: Servicios y transacciones declarativas")
class AadTexServicesTest {

    @Autowired StoreService storeService;
    @Autowired ProductService productService;
    @Autowired SaleService saleService;
    @Autowired StoreRepository stores;
    @Autowired ProductRepository products;
    @Autowired SaleRepository sales;
    @Autowired JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("Servicios de tienda y producto")
    void storeAndProductServices() {
        String code = "SV-" + UUID.randomUUID().toString().substring(0, 12);
        Store store = storeService.createStore(Store.builder().code(code).name("Servicio tienda")
                .country("España").region("EMEA").build());
        String sku = "SV-" + UUID.randomUUID().toString().substring(0, 12);
        Product product = productService.createProduct(Product.builder().sku(sku).name("Servicio producto")
                .price(new BigDecimal("12.00")).build());
        try {
            assertNotNull(storeService.getStoreById(store.id()));
            assertTrue(storeService.getAllStores().stream().anyMatch(s -> s.id().equals(store.id())));
            assertTrue(storeService.updateStore(Store.builder().id(store.id()).code(code)
                    .name("Tienda actualizada").country("España").region("EMEA").build()));
            assertEquals("Tienda actualizada", storeService.getStoreById(store.id()).name());
            assertNotNull(productService.getProductById(product.id()));
            assertTrue(productService.getAllProducts().stream().anyMatch(p -> p.id().equals(product.id())));
            assertThrows(IllegalArgumentException.class, () -> productService.createProduct(
                    Product.builder().sku("BAD-" + UUID.randomUUID()).name("Inválido")
                            .price(BigDecimal.ZERO).build()));
        } finally {
            productService.deleteProduct(product.id());
            storeService.deleteStore(store.id());
        }
    }

    @Test
    @DisplayName("Venta correcta: @Transactional confirma cabecera y detalles")
    void successfulSaleCommits() {
        Store store = createStore();
        Product first = createProduct("10.00");
        Product second = createProduct("25.00");
        try {
            BigDecimal totalBefore = saleService.getTotalSalesByStore(store.id());
            List<SaleDetail> details = List.of(
                    SaleDetail.builder().productId(first.id()).quantity(1).unitPrice(first.price()).build(),
                    SaleDetail.builder().productId(second.id()).quantity(2).unitPrice(second.price()).build());
            Sale sale = saleService.processSale(store.id(), details);
            assertNotNull(sale.id());
            assertEquals(0, new BigDecimal("60.00").compareTo(sale.total()));
            assertEquals(2, sales.countDetails(sale.id()));
            assertEquals(0, totalBefore.add(new BigDecimal("60.00"))
                    .compareTo(saleService.getTotalSalesByStore(store.id())));
        } finally {
            stores.delete(store.id());
            products.delete(first.id());
            products.delete(second.id());
        }
    }

    @Test
    @DisplayName("Fallo al insertar detalles: Spring revierte toda la venta")
    void failedSaleRollsBack() {
        Store store = createStore();
        Product product = createProduct("8.00");
        try {
            int before = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM venta", Integer.class);
            List<SaleDetail> duplicateDetails = List.of(
                    SaleDetail.builder().productId(product.id()).quantity(1).unitPrice(product.price()).build(),
                    SaleDetail.builder().productId(product.id()).quantity(2).unitPrice(product.price()).build());
            assertThrows(RuntimeException.class, () -> saleService.processSale(store.id(), duplicateDetails));
            int after = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM venta", Integer.class);
            assertEquals(before, after, "La cabecera insertada debe desaparecer tras el rollback");
        } finally {
            stores.delete(store.id());
            products.delete(product.id());
        }
    }

    private Store createStore() {
        String code = "TX-" + UUID.randomUUID().toString().substring(0, 12);
        return stores.create(Store.builder().code(code).name("Tienda transacción")
                .country("España").region("EMEA").build());
    }

    private Product createProduct(String price) {
        String sku = "TX-" + UUID.randomUUID().toString().substring(0, 12);
        return products.create(Product.builder().sku(sku).name("Producto transacción")
                .price(new BigDecimal(price)).build());
    }
}
