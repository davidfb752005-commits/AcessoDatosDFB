package com.dfb.aad.repository;

import com.dfb.aad.model.Product;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Repository
public class ProductRepository implements CrudRepository<Product, Integer> {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Product> mapper = (rs, rowNum) -> Product.builder()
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
        String sql = "INSERT INTO producto (sku, nombre, precio) VALUES (?, ?, ?)";
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, product.sku());
            ps.setString(2, product.name());
            ps.setBigDecimal(3, product.price());
            return ps;
        }, keys);
        Number key = keys.getKey();
        if (key == null) throw new IllegalStateException("PostgreSQL no devolvió el ID del producto");
        return Product.builder().id(key.intValue()).sku(product.sku()).name(product.name())
                .price(product.price()).build();
    }

    @Override
    public Product findById(Integer id) {
        return jdbcTemplate.query("SELECT id_producto, sku, nombre, precio FROM producto WHERE id_producto = ?",
                mapper, id).stream().findFirst().orElse(null);
    }

    @Override
    public List<Product> findAll() {
        return jdbcTemplate.query("SELECT id_producto, sku, nombre, precio FROM producto ORDER BY id_producto", mapper);
    }

    @Override
    public boolean update(Product product) {
        return jdbcTemplate.update("UPDATE producto SET sku=?, nombre=?, precio=? WHERE id_producto=?",
                product.sku(), product.name(), product.price(), product.id()) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        return jdbcTemplate.update("DELETE FROM producto WHERE id_producto=?", id) > 0;
    }
}
