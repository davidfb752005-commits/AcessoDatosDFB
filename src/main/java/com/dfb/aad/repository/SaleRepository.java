
package com.dfb.aad.repository;

import com.dfb.aad.config.PostgresqlDriver;
import com.dfb.aad.model.*;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class SaleRepository implements CrudRepository<Sale, Integer> {

 private final PostgresqlDriver db;

 public SaleRepository(PostgresqlDriver db) {
  this.db = db;
 }

 public Sale create(Sale x) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "INSERT INTO venta(id_tienda,fecha_venta,total) VALUES(?,?,?)",
           Statement.RETURN_GENERATED_KEYS
   )) {
    p.setInt(1, x.storeId());
    p.setTimestamp(
            2,
            Timestamp.valueOf(
                    x.saleDate() == null ? LocalDateTime.now() : x.saleDate()
            )
    );
    p.setBigDecimal(3, x.total());
    p.executeUpdate();

    try (ResultSet r = p.getGeneratedKeys()) {
     r.next();

     return new Sale(
             r.getInt(1),
             x.storeId(),
             x.saleDate(),
             x.total()
     );
    }
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public Sale findById(Integer id) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "SELECT * FROM venta WHERE id_venta=?"
   )) {
    p.setInt(1, id);

    try (ResultSet r = p.executeQuery()) {
     return r.next() ? map(r) : null;
    }
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public List<Sale> findAll() {
  List<Sale> a = new ArrayList<>();

  try {
   Connection c = db.getConnection();

   try (
           Statement s = c.createStatement();
           ResultSet r = s.executeQuery(
                   "SELECT * FROM venta ORDER BY id_venta"
           )
   ) {
    while (r.next()) {
     a.add(map(r));
    }
   } finally {
    db.releaseConnection(c);
   }

   return a;
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public boolean update(Sale x) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "UPDATE venta SET id_tienda=?,fecha_venta=?,total=? WHERE id_venta=?"
   )) {
    p.setInt(1, x.storeId());
    p.setTimestamp(
            2,
            Timestamp.valueOf(
                    x.saleDate() == null ? LocalDateTime.now() : x.saleDate()
            )
    );
    p.setBigDecimal(3, x.total());
    p.setInt(4, x.id());

    return p.executeUpdate() > 0;
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public boolean delete(Integer id) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "DELETE FROM venta WHERE id_venta=?"
   )) {
    p.setInt(1, id);
    return p.executeUpdate() > 0;
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public void createDetails(int saleId, List<SaleDetail> details) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "INSERT INTO detalle_venta(id_venta,id_producto,cantidad,precio_unitario) VALUES(?,?,?,?)"
   )) {
    for (SaleDetail d : details) {
     p.setInt(1, saleId);
     p.setInt(2, d.productId());
     p.setInt(3, d.quantity());
     p.setBigDecimal(4, d.unitPrice());
     p.addBatch();
    }

    p.executeBatch();
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public BigDecimal totalByStore(int storeId) {
  try {
   Connection c = db.getConnection();

   try (CallableStatement p = c.prepareCall(
           "{ ? = call calcular_total_ventas_tienda(?) }"
   )) {
    p.registerOutParameter(1, Types.NUMERIC);
    p.setInt(2, storeId);
    p.execute();

    return p.getBigDecimal(1);
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 private Sale map(ResultSet r) throws SQLException {
  Timestamp t = r.getTimestamp("fecha_venta");

  return new Sale(
          r.getInt("id_venta"),
          r.getInt("id_tienda"),
          t == null ? null : t.toLocalDateTime(),
          r.getBigDecimal("total")
  );
 }
}

