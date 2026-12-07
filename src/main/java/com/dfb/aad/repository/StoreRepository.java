
package com.dfb.aad.repository;

import com.dfb.aad.config.PostgresqlDriver;
import com.dfb.aad.model.Store;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class StoreRepository implements CrudRepository<Store, Integer> {

 private final PostgresqlDriver db;

 public StoreRepository(PostgresqlDriver db) {
  this.db = db;
 }

 public Store create(Store s) {
  String q = "INSERT INTO tienda(codigo,nombre,pais,region) VALUES(?,?,?,?)";

  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           q,
           Statement.RETURN_GENERATED_KEYS
   )) {
    p.setString(1, s.code());
    p.setString(2, s.name());
    p.setString(3, s.country());
    p.setString(4, s.region());
    p.executeUpdate();

    try (ResultSet r = p.getGeneratedKeys()) {
     r.next();

     return new Store(
             r.getInt(1),
             s.code(),
             s.name(),
             s.country(),
             s.region()
     );
    }
   } finally {
    db.releaseConnection(c);
   }
  } catch (SQLException e) {
   throw new RuntimeException(e);
  }
 }

 public Store findById(Integer id) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "SELECT * FROM tienda WHERE id_tienda=?"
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

 public List<Store> findAll() {
  List<Store> a = new ArrayList<>();

  try {
   Connection c = db.getConnection();

   try (
           Statement s = c.createStatement();
           ResultSet r = s.executeQuery(
                   "SELECT * FROM tienda ORDER BY id_tienda"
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

 public boolean update(Store s) {
  try {
   Connection c = db.getConnection();

   try (PreparedStatement p = c.prepareStatement(
           "UPDATE tienda SET codigo=?,nombre=?,pais=?,region=? WHERE id_tienda=?"
   )) {
    p.setString(1, s.code());
    p.setString(2, s.name());
    p.setString(3, s.country());
    p.setString(4, s.region());
    p.setInt(5, s.id());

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
           "DELETE FROM tienda WHERE id_tienda=?"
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

 private Store map(ResultSet r) throws SQLException {
  return new Store(
          r.getInt("id_tienda"),
          r.getString("codigo"),
          r.getString("nombre"),
          r.getString("pais"),
          r.getString("region")
  );
 }
}
