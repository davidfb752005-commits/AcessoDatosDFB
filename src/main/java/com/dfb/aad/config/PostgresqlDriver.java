
package com.dfb.aad.config;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class PostgresqlDriver {

 private final DatabaseProperties properties;

 private final ThreadLocal<Connection> transaction = new ThreadLocal<>();

 private final AtomicBoolean initialized = new AtomicBoolean(false);

 public PostgresqlDriver(DatabaseProperties properties) {
  this.properties = properties;
 }

 /**
  * Obtiene una conexión.
  * Si existe una transacción activa en este hilo,
  * reutiliza su conexión.
  */
 public Connection getConnection() throws SQLException {

  Connection current = transaction.get();

  if (current != null) {
   return current;
  }

  return DriverManager.getConnection(
          properties.getUrl(),
          properties.getUsername(),
          properties.getPassword()
  );
 }

 /**
  * Libera una conexión si no pertenece a una transacción activa.
  */
 public void releaseConnection(Connection connection) throws SQLException {

  if (connection != null
          && connection != transaction.get()
          && !connection.isClosed()) {

   connection.close();
  }
 }

 /**
  * Inicia una transacción manual.
  */
 public void beginTransaction() throws SQLException {

  if (transaction.get() != null) {
   throw new SQLException(
           "Ya existe una transacción activa en este hilo"
   );
  }

  Connection connection = DriverManager.getConnection(
          properties.getUrl(),
          properties.getUsername(),
          properties.getPassword()
  );

  try {
   connection.setAutoCommit(false);
   transaction.set(connection);

  } catch (SQLException e) {
   try {
    connection.close();
   } catch (SQLException closeError) {
    e.addSuppressed(closeError);
   }

   throw e;
  }
 }

 /**
  * Confirma los cambios de la transacción.
  */
 public void commit() throws SQLException {

  Connection connection = transaction.get();

  if (connection == null) {
   throw new SQLException("No hay transacción activa");
  }

  try {
   connection.commit();

  } finally {
   closeTransaction(connection);
  }
 }

 /**
  * Revierte los cambios de la transacción.
  */
 public void rollback() throws SQLException {

  Connection connection = transaction.get();

  if (connection == null) {
   return;
  }

  try {
   connection.rollback();

  } finally {
   closeTransaction(connection);
  }
 }

 /**
  * Cierra la conexión asociada a la transacción.
  */
 private void closeTransaction(Connection connection) throws SQLException {

  transaction.remove();

  try {
   if (!connection.isClosed()) {
    connection.setAutoCommit(true);
   }

  } finally {
   connection.close();
  }
 }

 /**
  * Inicializa la base de datos al arrancar Spring Boot.
  */
 @PostConstruct
 public void initialize() {

  if (!initialized.compareAndSet(false, true)) {
   return;
  }

  try {
   Class.forName(properties.getDriverClassName());

   executeStatements("sql/ddl/01_schema.sql", false);
   executeStatements("sql/ddl/02_procedures.sql", true);

  } catch (Exception e) {

   initialized.set(false);

   throw new IllegalStateException(
           "No se pudo inicializar el esquema PostgreSQL",
           e
   );
  }
 }

 /**
  * Carga y ejecuta un script SQL desde el classpath.
  *
  * @param resource ruta del recurso dentro de resources
  * @param executeAsSingleStatement indica si debe ejecutarse
  *                                 como una única sentencia
  */
 private void executeStatements(
         String resource,
         boolean executeAsSingleStatement
 ) throws IOException, SQLException {

  ClassPathResource sqlResource = new ClassPathResource(resource);

  String sql;

  try (InputStream inputStream = sqlResource.getInputStream()) {
   sql = new String(
           inputStream.readAllBytes(),
           StandardCharsets.UTF_8
   );
  }

  try (
          Connection connection = DriverManager.getConnection(
                  properties.getUrl(),
                  properties.getUsername(),
                  properties.getPassword()
          );

          Statement statement = connection.createStatement()
  ) {

   if (executeAsSingleStatement) {

    if (!sql.isBlank()) {
     statement.execute(sql);
    }

   } else {

    for (String part : sql.split(";")) {

     String command = part.trim();

     if (!command.isEmpty()) {
      statement.execute(command);
     }
    }
   }
  }
 }
}
