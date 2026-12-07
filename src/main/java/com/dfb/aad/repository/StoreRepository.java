package com.dfb.aad.repository;

import com.dfb.aad.model.Store;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Repository
public class StoreRepository implements CrudRepository<Store, Integer> {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Store> mapper = (rs, rowNum) -> Store.builder()
            .id(rs.getInt("id_tienda"))
            .code(rs.getString("codigo"))
            .name(rs.getString("nombre"))
            .country(rs.getString("pais"))
            .region(rs.getString("region"))
            .build();

    public StoreRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Store create(Store store) {
        String sql = "INSERT INTO tienda (codigo, nombre, pais, region) VALUES (?, ?, ?, ?)";
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, store.code());
            ps.setString(2, store.name());
            ps.setString(3, store.country());
            ps.setString(4, store.region());
            return ps;
        }, keys);
        Number key = keys.getKey();
        if (key == null) throw new IllegalStateException("PostgreSQL no devolvió el ID de la tienda");
        return Store.builder().id(key.intValue()).code(store.code()).name(store.name())
                .country(store.country()).region(store.region()).build();
    }

    @Override
    public Store findById(Integer id) {
        return jdbcTemplate.query("SELECT id_tienda, codigo, nombre, pais, region FROM tienda WHERE id_tienda = ?",
                mapper, id).stream().findFirst().orElse(null);
    }

    @Override
    public List<Store> findAll() {
        return jdbcTemplate.query("SELECT id_tienda, codigo, nombre, pais, region FROM tienda ORDER BY id_tienda", mapper);
    }

    @Override
    public boolean update(Store store) {
        return jdbcTemplate.update("UPDATE tienda SET codigo=?, nombre=?, pais=?, region=? WHERE id_tienda=?",
                store.code(), store.name(), store.country(), store.region(), store.id()) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        return jdbcTemplate.update("DELETE FROM tienda WHERE id_tienda=?", id) > 0;
    }
}
