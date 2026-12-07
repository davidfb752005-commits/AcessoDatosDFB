
package com.dfb.aad.service;

import com.dfb.aad.config.PostgresqlDriver;
import com.dfb.aad.model.Sale;
import com.dfb.aad.model.SaleDetail;
import com.dfb.aad.repository.ProductRepository;
import com.dfb.aad.repository.SaleRepository;
import com.dfb.aad.repository.StoreRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SaleService {

 private final PostgresqlDriver db;
 private final StoreRepository stores;
 private final ProductRepository products;
 private final SaleRepository sales;

 public SaleService(
         PostgresqlDriver db,
         StoreRepository stores,
         ProductRepository products,
         SaleRepository sales
 ) {
  this.db = db;
  this.stores = stores;
  this.products = products;
  this.sales = sales;
 }

 public Sale processSale(Integer storeId, List<SaleDetail> details) {

  // Comprobar que la tienda existe.
  if (storeId == null || stores.findById(storeId) == null) {
   throw new IllegalArgumentException("La tienda no existe");
  }

  // Comprobar que la venta contiene detalles.
  if (details == null || details.isEmpty()) {
   throw new IllegalArgumentException(
           "La venta debe contener detalles"
   );
  }

  BigDecimal total = BigDecimal.ZERO;

  // Validar los detalles y calcular el importe total.
  for (SaleDetail detail : details) {

   if (detail == null
           || detail.productId() == null
           || detail.quantity() == null
           || detail.quantity() <= 0
           || detail.unitPrice() == null
           || detail.unitPrice().signum() <= 0) {

    throw new IllegalArgumentException(
            "Detalle de venta no válido"
    );
   }

   // Comprobar que el producto existe.
   if (products.findById(detail.productId()) == null) {
    throw new IllegalArgumentException(
            "El producto con ID " + detail.productId() + " no existe"
    );
   }

   // Acumular el importe del detalle.
   BigDecimal subtotal = detail.unitPrice().multiply(
           BigDecimal.valueOf(detail.quantity())
   );

   total = total.add(subtotal);
  }

  try {
   // Iniciar la transacción.
   db.beginTransaction();

   // Crear la venta principal.
   Sale created = sales.create(
           new Sale(
                   null,
                   storeId,
                   LocalDateTime.now(),
                   total
           )
   );

   // Guardar los detalles asociados a la venta.
   sales.createDetails(created.id(), details);

   // Confirmar todos los cambios.
   db.commit();

   return created;

  } catch (Exception e) {

   // Revertir los cambios si ocurre algún error.
   try {
    db.rollback();
   } catch (SQLException rollback) {
    e.addSuppressed(rollback);
   }

   throw new RuntimeException(
           "No se pudo procesar la venta; se ha revertido la transacción",
           e
   );
  }
 }

 public BigDecimal getTotalSalesByStore(Integer storeId) {
  return sales.totalByStore(storeId);
 }
}
