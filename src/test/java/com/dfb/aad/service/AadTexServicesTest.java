
package com.dfb.aad.service;

import com.dfb.aad.config.PostgresqlDriver;
import com.dfb.aad.model.Product;
import com.dfb.aad.model.Sale;
import com.dfb.aad.model.SaleDetail;
import com.dfb.aad.model.Store;
import com.dfb.aad.repository.ProductRepository;
import com.dfb.aad.repository.SaleRepository;
import com.dfb.aad.repository.StoreRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AadTexServicesTest {

    @Autowired
    private StoreService storeService;

    @Autowired
    private ProductService productService;

    @Autowired
    private SaleService saleService;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private SaleRepository saleRepository;

    @Autowired
    private PostgresqlDriver db;

    private final List<Integer> createdStoreIds = new ArrayList<>();
    private final List<Integer> createdProductIds = new ArrayList<>();
    private final List<Integer> createdSaleIds = new ArrayList<>();

    @AfterEach
    void cleanDatabase() {

        for (Integer id : createdSaleIds) {
            saleRepository.delete(id);
        }

        for (Integer id : createdProductIds) {
            productRepository.delete(id);
        }

        for (Integer id : createdStoreIds) {
            storeRepository.delete(id);
        }

        createdSaleIds.clear();
        createdProductIds.clear();
        createdStoreIds.clear();
    }

    @Test
    void testStoreService() {

        String code = "ST-" +
                UUID.randomUUID().toString().substring(0, 12);

        Store store = new Store(
                null,
                code,
                "Tienda de servicios",
                "España",
                "Andalucía"
        );

        // CREATE
        Store created = storeService.createStore(store);

        assertNotNull(created);
        assertNotNull(created.id());

        createdStoreIds.add(created.id());

        // FIND BY ID
        Store found = storeService.getStoreById(created.id());

        assertNotNull(found);
        assertEquals(code, found.code());

        // FIND ALL
        List<Store> stores = storeService.getAllStores();

        assertTrue(
                stores.stream().anyMatch(s -> s.id().equals(created.id()))
        );

        // UPDATE
        Store updated = new Store(
                created.id(),
                code,
                "Tienda actualizada",
                "España",
                "Huelva"
        );

        assertTrue(storeService.updateStore(updated));

        Store updatedStore = storeService.getStoreById(created.id());

        assertNotNull(updatedStore);
        assertEquals("Tienda actualizada", updatedStore.name());

        // DELETE
        assertTrue(storeService.deleteStore(created.id()));

        assertNull(storeService.getStoreById(created.id()));

        createdStoreIds.remove(created.id());
    }

    @Test
    void testProductService() {

        String sku = "SKU-" + UUID.randomUUID();

        Product product = new Product(
                null,
                sku,
                "Producto de servicios",
                new BigDecimal("15.50")
        );

        // CREATE
        Product created = productService.createProduct(product);

        assertNotNull(created);
        assertNotNull(created.id());

        createdProductIds.add(created.id());

        // FIND BY ID
        Product found = productService.getProductById(created.id());

        assertNotNull(found);
        assertEquals(sku, found.sku());

        // FIND ALL
        List<Product> products = productService.getAllProducts();

        assertTrue(
                products.stream().anyMatch(p -> p.id().equals(created.id()))
        );

        // UPDATE
        Product updated = new Product(
                created.id(),
                sku,
                "Producto actualizado",
                new BigDecimal("20.00")
        );

        assertTrue(productService.updateProduct(updated));

        Product updatedProduct = productService.getProductById(created.id());

        assertNotNull(updatedProduct);
        assertEquals("Producto actualizado", updatedProduct.name());

        // Comprobar la validación del precio.
        assertThrows(
                IllegalArgumentException.class,
                () -> productService.createProduct(
                        new Product(
                                null,
                                "INVALID-" + UUID.randomUUID(),
                                "Producto inválido",
                                BigDecimal.ZERO
                        )
                )
        );

        // DELETE
        assertTrue(productService.deleteProduct(created.id()));

        assertNull(productService.getProductById(created.id()));

        createdProductIds.remove(created.id());
    }

    @Test
    void testProcessSaleAndPersistDetails() throws Exception {

        // Crear tienda.
        Store store = storeService.createStore(
                new Store(
                        null,
                        "ST-" + UUID.randomUUID().toString().substring(0, 12),
                        "Tienda de ventas",
                        "España",
                        "Andalucía"
                )
        );

        createdStoreIds.add(store.id());

        // Crear producto.
        Product product = productService.createProduct(
                new Product(
                        null,
                        "SKU-" + UUID.randomUUID(),
                        "Producto para venta",
                        new BigDecimal("10.00")
                )
        );

        createdProductIds.add(product.id());

        // Crear detalles de la venta.
        List<SaleDetail> details = List.of(
                new SaleDetail(
                        null,
                        product.id(),
                        2,
                        new BigDecimal("10.00")
                )
        );

        // Procesar venta.
        Sale sale = saleService.processSale(store.id(), details);

        assertNotNull(sale);
        assertNotNull(sale.id());

        createdSaleIds.add(sale.id());

        assertEquals(
                0,
                new BigDecimal("20.00").compareTo(sale.total())
        );

        // Comprobar que la venta se ha guardado.
        Sale savedSale = saleRepository.findById(sale.id());

        assertNotNull(savedSale);
        assertEquals(store.id(), savedSale.storeId());

        // Comprobar que el detalle se ha persistido.
        try (Connection connection = db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM detalle_venta WHERE id_venta = ?"
             )) {

            statement.setInt(1, sale.id());

            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(1, result.getInt(1));
            }
        }

        // Comprobar el total de ventas de la tienda.
        BigDecimal total = saleService.getTotalSalesByStore(store.id());

        assertEquals(
                0,
                new BigDecimal("20.00").compareTo(total)
        );
    }

    @Test
    void testProcessSaleRollbackOnFailure() throws Exception {

        // Crear una tienda válida.
        Store store = storeService.createStore(
                new Store(
                        null,
                        "ST-" + UUID.randomUUID().toString().substring(0, 12),
                        "Tienda rollback",
                        "España",
                        "Andalucía"
                )
        );

        createdStoreIds.add(store.id());

        // Crear un producto válido.
        Product product = productService.createProduct(
                new Product(
                        null,
                        "SKU-" + UUID.randomUUID(),
                        "Producto para rollback",
                        new BigDecimal("10.00")
                )
        );

        createdProductIds.add(product.id());

        // Intentar insertar dos detalles del mismo producto.
        // La clave primaria (id_venta, id_producto) impedirá
        // insertar el segundo detalle.
        List<SaleDetail> details = List.of(
                new SaleDetail(
                        null,
                        product.id(),
                        1,
                        new BigDecimal("10.00")
                ),
                new SaleDetail(
                        null,
                        product.id(),
                        2,
                        new BigDecimal("10.00")
                )
        );

        int salesBefore = countSalesInDb();

        // La operación debe fallar y revertir la transacción.
        assertThrows(
                RuntimeException.class,
                () -> saleService.processSale(store.id(), details)
        );

        int salesAfter = countSalesInDb();

        // La venta creada antes del fallo tampoco debe permanecer.
        assertEquals(
                salesBefore,
                salesAfter,
                "La venta debería haberse revertido al fallar la inserción de detalles"
        );
    }

    @Test
    void testProcessSaleValidation() {

        // No debe permitir una venta sin detalles.
        assertThrows(
                IllegalArgumentException.class,
                () -> saleService.processSale(1, List.of())
        );

        // No debe permitir una venta con una tienda inexistente.
        assertThrows(
                IllegalArgumentException.class,
                () -> saleService.processSale(
                        999999,
                        List.of(
                                new SaleDetail(
                                        null,
                                        1,
                                        1,
                                        new BigDecimal("10.00")
                                )
                        )
                )
        );
    }

    private int countSalesInDb() throws Exception {

        try (Connection connection = db.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM venta"
             );
             ResultSet result = statement.executeQuery()) {

            assertTrue(result.next());

            return result.getInt(1);
        }
    }
}
