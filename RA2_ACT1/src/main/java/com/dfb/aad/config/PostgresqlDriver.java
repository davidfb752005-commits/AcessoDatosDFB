package com.dfb.aad.config;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.file.*;
import java.sql.*;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class PostgresqlDriver {
 private final DatabaseProperties properties;
 private final ThreadLocal<Connection> transaction = new ThreadLocal<>();
 private final AtomicBoolean initialized = new AtomicBoolean(false);
 public PostgresqlDriver(DatabaseProperties properties){this.properties=properties;}
 public Connection getConnection() throws SQLException {
  Connection current=transaction.get();
  if(current!=null) return current;
  return DriverManager.getConnection(properties.getUrl(),properties.getUsername(),properties.getPassword());
 }
 public void releaseConnection(Connection c) throws SQLException {
  if(c!=null && c!=transaction.get() && !c.isClosed()) c.close();
 }
 public void beginTransaction() throws SQLException {
  if(transaction.get()!=null) throw new SQLException("Ya existe una transacción activa en este hilo");
  Connection c=DriverManager.getConnection(properties.getUrl(),properties.getUsername(),properties.getPassword());
  c.setAutoCommit(false); transaction.set(c);
 }
 public void commit() throws SQLException {
  Connection c=transaction.get(); if(c==null) throw new SQLException("No hay transacción activa");
  try { c.commit(); } finally { closeTransaction(c); }
 }
 public void rollback() throws SQLException {
  Connection c=transaction.get(); if(c==null) return;
  try { c.rollback(); } finally { closeTransaction(c); }
 }
 private void closeTransaction(Connection c) throws SQLException { transaction.remove(); c.setAutoCommit(true); c.close(); }
 @PostConstruct public void initialize() {
  if(!initialized.compareAndSet(false,true)) return;
  try {
   Class.forName(properties.getDriverClassName());
   executeScript("sql/ddl/01_schema.sql"); executeScript("sql/ddl/02_procedures.sql");
  } catch(Exception e) { initialized.set(false); throw new IllegalStateException("No se pudo inicializar el esquema PostgreSQL",e); }
 }
 private void executeScript(String resource) throws IOException, SQLException {
  Path path=Paths.get("src/main/resources",resource);
  String sql=Files.readString(path);
  try(Connection c=DriverManager.getConnection(properties.getUrl(),properties.getUsername(),properties.getPassword());
      Statement st=c.createStatement()) {
   for(String part:sql.split(";")) { String s=part.trim(); if(!s.isEmpty()) st.execute(s); }
  }
 }
}
