package com.dfb.aad.config;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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

 public void releaseConnection(Connection connection) throws SQLException {
  if(connection!=null && connection!=transaction.get() && !connection.isClosed()) connection.close();
 }

 public void beginTransaction() throws SQLException {
  if(transaction.get()!=null) throw new SQLException("Ya existe una transacción activa en este hilo");
  Connection connection=DriverManager.getConnection(properties.getUrl(),properties.getUsername(),properties.getPassword());
  connection.setAutoCommit(false);
  transaction.set(connection);
 }

 public void commit() throws SQLException {
  Connection connection=transaction.get();
  if(connection==null) throw new SQLException("No hay transacción activa");
  try { connection.commit(); } finally { closeTransaction(connection); }
 }

 public void rollback() throws SQLException {
  Connection connection=transaction.get();
  if(connection==null) return;
  try { connection.rollback(); } finally { closeTransaction(connection); }
 }

 private void closeTransaction(Connection connection) throws SQLException {
  transaction.remove();
  try { connection.setAutoCommit(true); } finally { connection.close(); }
 }

 @PostConstruct
 public void initialize() {
  if(!initialized.compareAndSet(false,true)) return;
  try {
   Class.forName(properties.getDriverClassName());
   executeStatements("sql/ddl/01_schema.sql", false);
   executeStatements("sql/ddl/02_procedures.sql", true);
  } catch(Exception e) {
   initialized.set(false);
   throw new IllegalStateException("No se pudo inicializar el esquema PostgreSQL",e);
  }
 }

 private void executeStatements(String resource, boolean executeAsSingleStatement) throws IOException, SQLException {
  Path path=Path.of("src/main/resources",resource);
  String sql=Files.readString(path);
  try(Connection connection=DriverManager.getConnection(properties.getUrl(),properties.getUsername(),properties.getPassword());
      Statement statement=connection.createStatement()) {
   if(executeAsSingleStatement) {
    if(!sql.isBlank()) statement.execute(sql);
   } else {
    for(String part:sql.split(";")) {
     String command=part.trim();
     if(!command.isEmpty()) statement.execute(command);
    }
   }
  }
 }
}
