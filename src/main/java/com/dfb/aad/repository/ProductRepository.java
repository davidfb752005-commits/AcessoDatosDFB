
package com.dfb.aad.repository;

import com.dfb.aad.model.Product;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.List;

@Repository
public class ProductRepository implements CrudRepository<Product, Integer> {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Product> rowMapper = (rs, rowNum) ->
            Product.builder()
                    .id(rs.getInt("id_producto"))
                    .sku(rs.getString("sku"))
                    .name(rs.getString("nombre"))
                    .price(rs.getBigDecimal("precio"))
                    .build();

    public ProductRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Product create(Product product) {
        String sql = """
                INSERT INTO producto (sku, nombre, precio)
                VALUES (?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    new String[]{"id_producto"}
            );
            ps.setString(1, product.sku());
            ps.setString(2, product.name());
            ps.setBigDecimal(3, product.price());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        return findById(key.intValue());
    }

    @Override
    public Product findById(Integer id) {
        String sql = "SELECT * FROM producto WHERE id_producto = ?";

        List<Product> products = jdbcTemplate.query(sql, rowMapper, id);

        return products.stream().findFirst().orElse(null);
    }

    @Override
    public List<Product> findAll() {
        String sql = "SELECT * FROM producto ORDER BY id_producto";

        return jdbcTemplate.query(sql, rowMapper);
    }

    @Override
    public boolean update(Product product) {
        String sql = """
                UPDATE producto
                SET sku = ?, nombre = ?, precio = ?
                WHERE id_producto = ?
                """;

        return jdbcTemplate.update(
                sql,
                product.sku(),
                product.name(),
                product.price(),
                product.id()
        ) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM producto WHERE id_producto = ?";

        return jdbcTemplate.update(sql, id) > 0;
    }
}
