
package com.dfb.aad.repository;

import com.dfb.aad.model.Product;
import com.dfb.aad.model.Sale;
import com.dfb.aad.model.SaleDetail;
import com.dfb.aad.model.Store;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AadTexRepositoriesTest {

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SaleRepository saleRepository;

    private final List<Integer> createdStoreIds = new ArrayList<>();
    private final List<Integer> createdProductIds = new ArrayList<>();
    private final List<Integer> createdSaleIds = new ArrayList<>();

    @AfterEach
    void cleanDatabase() {

        // Eliminar primero las ventas y sus detalles.
        for (Integer id : createdSaleIds) {
            saleRepository.delete(id);
        }

        // Eliminar los productos.
        for (Integer id : createdProductIds) {
            productRepository.delete(id);
        }

        // Eliminar las tiendas.
        for (Integer id : createdStoreIds) {
            storeRepository.delete(id);
        }

        createdSaleIds.clear();
        createdProductIds.clear();
        createdStoreIds.clear();
    }

    @Test
    void testStoreCrud() {

        // El código no puede superar los 20 caracteres.
        String uniqueCode = "ST-" +
                UUID.randomUUID().toString().substring(0, 12);

        Store store = new Store(
                null,
                uniqueCode,
                "Tienda de prueba",
                "España",
                "Andalucía"
        );

        // CREATE
        Store created = storeRepository.create(store);

        assertNotNull(created);
        assertNotNull(created.id());

        createdStoreIds.add(created.id());

        // FIND BY ID
        Store found = storeRepository.findById(created.id());

        assertNotNull(found);
        assertEquals(uniqueCode, found.code());
        assertEquals("Tienda de prueba", found.name());

        // FIND ALL
        List<Store> stores = storeRepository.findAll();

        assertTrue(
                stores.stream().anyMatch(s -> s.id().equals(created.id()))
        );

        // UPDATE
        Store updated = new Store(
                created.id(),
                uniqueCode,
                "Tienda modificada",
                "España",
                "Huelva"
        );

        assertTrue(storeRepository.update(updated));

        Store updatedStore = storeRepository.findById(created.id());

        assertNotNull(updatedStore);
        assertEquals("Tienda modificada", updatedStore.name());
        assertEquals("Huelva", updatedStore.region());

        // DELETE
        assertTrue(storeRepository.delete(created.id()));

        assertNull(storeRepository.findById(created.id()));

        createdStoreIds.remove(created.id());
    }

    @Test
    void testProductCrud() {

        String uniqueSku = "SKU-" + UUID.randomUUID();

        Product product = new Product(
                null,
                uniqueSku,
                "Producto de prueba",
                new BigDecimal("19.99")
        );

        // CREATE
        Product created = productRepository.create(product);

        assertNotNull(created);
        assertNotNull(created.id());

        createdProductIds.add(created.id());

        // FIND BY ID
        Product found = productRepository.findById(created.id());

        assertNotNull(found);
        assertEquals(uniqueSku, found.sku());
        assertEquals(
                0,
                new BigDecimal("19.99").compareTo(found.price())
        );

        // FIND ALL
        List<Product> products = productRepository.findAll();

        assertTrue(
                products.stream().anyMatch(p -> p.id().equals(created.id()))
        );

        // UPDATE
        Product updated = new Product(
                created.id(),
                uniqueSku,
                "Producto modificado",
                new BigDecimal("29.99")
        );

        assertTrue(productRepository.update(updated));

        Product updatedProduct = productRepository.findById(created.id());

        assertNotNull(updatedProduct);
        assertEquals("Producto modificado", updatedProduct.name());
        assertEquals(
                0,
                new BigDecimal("29.99").compareTo(updatedProduct.price())
        );

        // DELETE
        assertTrue(productRepository.delete(created.id()));

        assertNull(productRepository.findById(created.id()));

        createdProductIds.remove(created.id());
    }

    @Test
    void testSaleCrudAndDetailsPersistence() {

        // Crear una tienda para asociarla a la venta.
        String uniqueStoreCode = "ST-" +
                UUID.randomUUID().toString().substring(0, 12);

        Store store = storeRepository.create(
                new Store(
                        null,
                        uniqueStoreCode,
                        "Tienda de ventas",
                        "España",
                        "Andalucía"
                )
        );

        createdStoreIds.add(store.id());

        // Crear un producto para asociarlo al detalle.
        Product product = productRepository.create(
                new Product(
                        null,
                        "SKU-" + UUID.randomUUID(),
                        "Producto de venta",
                        new BigDecimal("10.00")
                )
        );

        createdProductIds.add(product.id());

        BigDecimal total = new BigDecimal("20.00");

        Sale sale = new Sale(
                null,
                store.id(),
                LocalDateTime.now(),
                total
        );

        // CREATE
        Sale created = saleRepository.create(sale);

        assertNotNull(created);
        assertNotNull(created.id());

        createdSaleIds.add(created.id());

        // FIND BY ID
        Sale found = saleRepository.findById(created.id());

        assertNotNull(found);
        assertEquals(store.id(), found.storeId());
        assertEquals(0, total.compareTo(found.total()));

        // FIND ALL
        List<Sale> sales = saleRepository.findAll();

        assertTrue(
                sales.stream().anyMatch(s -> s.id().equals(created.id()))
        );

        // UPDATE
        Sale updated = new Sale(
                created.id(),
                store.id(),
                created.saleDate(),
                new BigDecimal("25.00")
        );

        assertTrue(saleRepository.update(updated));

        Sale updatedSale = saleRepository.findById(created.id());

        assertNotNull(updatedSale);
        assertEquals(
                0,
                new BigDecimal("25.00").compareTo(updatedSale.total())
        );

        // CREATE DETAILS
        List<SaleDetail> details = List.of(
                new SaleDetail(
                        created.id(),
                        product.id(),
                        2,
                        new BigDecimal("10.00")
                )
        );

        assertDoesNotThrow(
                () -> saleRepository.createDetails(created.id(), details)
        );

        // Comprobar la función de cálculo de ventas por tienda.
        BigDecimal storeTotal = saleRepository.totalByStore(store.id());

        assertNotNull(storeTotal);
        assertEquals(
                0,
                new BigDecimal("25.00").compareTo(storeTotal)
        );

        // DELETE
        assertTrue(saleRepository.delete(created.id()));

        assertNull(saleRepository.findById(created.id()));

        createdSaleIds.remove(created.id());
    }

    @Test
    void testSqlInjectionProtection() {

        // Este texto debe tratarse como un valor literal,
        // no como una instrucción SQL.
        String maliciousCode = "' OR '1'='1";

        Store store = new Store(
                null,
                maliciousCode,
                "Tienda SQL Injection",
                "España",
                "Andalucía"
        );

        Store created = storeRepository.create(store);

        assertNotNull(created);
        assertNotNull(created.id());

        createdStoreIds.add(created.id());

        Store found = storeRepository.findById(created.id());

        assertNotNull(found);
        assertEquals(maliciousCode, found.code());
    }
}


