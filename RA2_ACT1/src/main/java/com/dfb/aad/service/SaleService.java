package com.dfb.aad.service;

import com.dfb.aad.config.PostgresqlDriver;
import com.dfb.aad.model.*;
import com.dfb.aad.repository.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.sql.SQLException;

@Service
public class SaleService {
 private final PostgresqlDriver db;
 private final StoreRepository stores;
 private final SaleRepository productsUnused;
 private final SaleRepository sales;

 public SaleService(PostgresqlDriver db,StoreRepository stores,ProductRepository products,SaleRepository sales) {
  this.db=db; this.stores=stores; this.productsUnused=sales; this.sales=sales;
 }

 public Sale processSale(Integer storeId,List<SaleDetail> details) {
  if(stores.findById(storeId)==null) throw new IllegalArgumentException("La tienda no existe");
  if(details==null || details.isEmpty()) throw new IllegalArgumentException("La venta debe contener detalles");
  BigDecimal total=BigDecimal.ZERO;
  for(SaleDetail detail:details) {
   if(detail.productId()==null || detail.quantity()==null || detail.quantity()<=0 ||
      detail.unitPrice()==null || detail.unitPrice().signum()<=0)
    throw new IllegalArgumentException("Detalle de venta no válido");
   total=total.add(detail.unitPrice().multiply(BigDecimal.valueOf(detail.quantity())));
  }
  try {
   db.beginTransaction();
   Sale created=sales.create(new Sale(null,storeId,LocalDateTime.now(),total));
   sales.createDetails(created.id(),details);
   db.commit();
   return created;
  } catch(Exception e) {
   try { db.rollback(); } catch(SQLException rollback) { e.addSuppressed(rollback); }
   throw new RuntimeException("No se pudo procesar la venta; se ha revertido la transacción",e);
  }
 }

 public BigDecimal getTotalSalesByStore(Integer storeId) { return sales.totalByStore(storeId); }
}
