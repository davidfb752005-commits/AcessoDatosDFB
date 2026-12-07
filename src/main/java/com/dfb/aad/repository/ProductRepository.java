
package com.dfb.aad.repository;

import com.dfb.aad.config.PostgresqlDriver;
import com.dfb.aad.model.Product;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ProductRepository implements CrudRepository<Product, Integer> {

 private final PostgresqlDriver db;

 public ProductRepository(PostgresqlDriver db) {
  this.db = db;
 }

 public Product create(Product x) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "INSERT INTO producto(sku,nombre,precio) VALUES(?,?,?)",
           Statement.RETURN_GENERATED_KEYS
   )) {
    p.setString(1, x.sku());
    p.setString(2, x.name());
    p.setBigDecimal(3, x.price());
    p.executeUpdate();

    try (ResultSet r = p.getGeneratedKeys()) {
     r.next();
     return new Product(
             r.getInt(1),
             x.sku(),
             x.name(),
             x.price()
     );
    }
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public Product findById(Integer id) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "SELECT * FROM producto WHERE id_producto=?"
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

 public List<Product> findAll() {
  List<Product> a = new ArrayList<>();

  try {
   Connection c = db.getConnection();

   try (
           Statement s = c.createStatement();
           ResultSet r = s.executeQuery(
                   "SELECT * FROM producto ORDER BY id_producto"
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

 public boolean update(Product x) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "UPDATE producto SET sku=?,nombre=?,precio=? WHERE id_producto=?"
   )) {
    p.setString(1, x.sku());
    p.setString(2, x.name());
    p.setBigDecimal(3, x.price());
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
           "DELETE FROM producto WHERE id_producto=?"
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

 private Product map(ResultSet r) throws SQLException {
  return new Product(
          r.getInt("id_producto"),
          r.getString("sku"),
          r.getString("nombre"),
          r.getBigDecimal("precio")
  );
 }
}

