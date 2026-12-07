
package com.dfb.aad.repository;

import com.dfb.aad.model.Product;
import com.dfb.aad.model.Sale;
import com.dfb.aad.model.Store;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("Suite 1: Repositorios Spring JDBC")
class AadTexRepositoriesTest {

    @Autowired
    StoreRepository stores;

    @Autowired
    ProductRepository products;

    @Autowired
    SaleRepository sales;

    @Test
    @DisplayName("CRUD completo de tiendas")
    void storeCrud() {
        String code = "ST-" + UUID.randomUUID().toString().substring(0, 12);

        Store created = stores.create(
                Store.builder()
                        .code(code)
                        .name("Tienda test")
                        .country("España")
                        .region("EMEA")
                        .build()
        );

        try {
            assertNotNull(created.id());
            assertEquals("Tienda test", stores.findById(created.id()).name());
            assertTrue(stores.findAll().stream()
                    .anyMatch(s -> s.id().equals(created.id())));

            Store changed = Store.builder()
                    .id(created.id())
                    .code(code)
                    .name("Tienda modificada")
                    .country("Francia")
                    .region("EMEA")
                    .build();

            assertTrue(stores.update(changed));
            assertEquals("Francia", stores.findById(created.id()).country());

        } finally {
            stores.delete(created.id());
        }

        assertNull(stores.findById(created.id()));
    }

    @Test
    @DisplayName("CRUD completo de productos")
    void productCrud() {
        String sku = "SKU-" + UUID.randomUUID().toString().substring(0, 12);

        Product created = products.create(
                Product.builder()
                        .sku(sku)
                        .name("Producto test")
                        .price(new BigDecimal("19.95"))
                        .build()
        );

        try {
            assertNotNull(created.id());
            assertEquals("Producto test", products.findById(created.id()).name());
            assertTrue(products.findAll().stream()
                    .anyMatch(p -> p.id().equals(created.id())));

            Product changed = Product.builder()
                    .id(created.id())
                    .sku(sku)
                    .name("Producto editado")
                    .price(new BigDecimal("25.50"))
                    .build();

            assertTrue(products.update(changed));

            assertEquals(
                    0,
                    new BigDecimal("25.50")
                            .compareTo(products.findById(created.id()).price())
            );

        } finally {
            products.delete(created.id());
        }

        assertNull(products.findById(created.id()));
    }

    @Test
    @DisplayName("CRUD de ventas y cálculo SimpleJdbcCall")
    void saleCrudAndFunction() {
        String code = "ST-" + UUID.randomUUID().toString().substring(0, 12);

        Store store = stores.create(
                Store.builder()
                        .code(code)
                        .name("Tienda venta")
                        .country("España")
                        .region("EMEA")
                        .build()
        );

        String sku = "SKU-" + UUID.randomUUID().toString().substring(0, 12);

        Product product = products.create(
                Product.builder()
                        .sku(sku)
                        .name("Producto venta")
                        .price(new BigDecimal("10.00"))
                        .build()
        );

        BigDecimal totalBefore = sales.calculateTotalSalesByStore(store.id());

        LocalDateTime saleDate = LocalDateTime.now().withNano(0);

        Sale sale = sales.create(
                Sale.builder()
                        .storeId(store.id())
                        .saleDate(saleDate)
                        .total(new BigDecimal("10.00"))
                        .build()
        );

        try {
            assertNotNull(sales.findById(sale.id()));

            assertTrue(sales.findAll().stream()
                    .anyMatch(s -> s.id().equals(sale.id())));

            LocalDateTime updatedDate = saleDate.plusDays(1);

            Sale changed = Sale.builder()
                    .id(sale.id())
                    .storeId(store.id())
                    .saleDate(updatedDate)
                    .total(new BigDecimal("15.00"))
                    .build();

            assertTrue(sales.update(changed));

            Sale updatedSale = sales.findById(sale.id());

            assertEquals(
                    0,
                    new BigDecimal("15.00").compareTo(updatedSale.total())
            );

            assertEquals(updatedDate, updatedSale.saleDate());

            assertEquals(
                    0,
                    totalBefore.add(new BigDecimal("15.00"))
                            .compareTo(sales.calculateTotalSalesByStore(store.id()))
            );

            assertTrue(sales.delete(sale.id()));
            assertNull(sales.findById(sale.id()));

        } finally {
            sales.delete(sale.id());
            products.delete(product.id());
            stores.delete(store.id());
        }
    }

    @Test
    @DisplayName("Los parámetros se tratan como datos y no como SQL")
    void sqlInjectionIsParameterized() {
        String code = "INJ-" + UUID.randomUUID().toString().substring(0, 10);
        String payload = "' OR '1'='1";

        Store created = stores.create(
                Store.builder()
                        .code(code)
                        .name(payload)
                        .country("España")
                        .region("EMEA")
                        .build()
        );

        try {
            assertEquals(payload, stores.findById(created.id()).name());
        } finally {
            stores.delete(created.id());
        }
    }
}
