
package com.dfb.aad.repository;

import com.dfb.aad.model.Store;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.util.List;

@Repository
public class StoreRepository implements CrudRepository<Store, Integer> {

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Store> rowMapper = (rs, rowNum) ->
            Store.builder()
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
        String sql = """
                INSERT INTO tienda (codigo, nombre, pais, region)
                VALUES (?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    new String[]{"id_tienda"}
            );
            ps.setString(1, store.code());
            ps.setString(2, store.name());
            ps.setString(3, store.country());
            ps.setString(4, store.region());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        return findById(key.intValue());
    }

    @Override
    public Store findById(Integer id) {
        String sql = "SELECT * FROM tienda WHERE id_tienda = ?";

        List<Store> stores = jdbcTemplate.query(sql, rowMapper, id);

        return stores.stream().findFirst().orElse(null);
    }

    @Override
    public List<Store> findAll() {
        String sql = "SELECT * FROM tienda ORDER BY id_tienda";

        return jdbcTemplate.query(sql, rowMapper);
    }

    @Override
    public boolean update(Store store) {
        String sql = """
                UPDATE tienda
                SET codigo = ?, nombre = ?, pais = ?, region = ?
                WHERE id_tienda = ?
                """;

        return jdbcTemplate.update(
                sql,
                store.code(),
                store.name(),
                store.country(),
                store.region(),
                store.id()
        ) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM tienda WHERE id_tienda = ?";

        return jdbcTemplate.update(sql, id) > 0;
    }
}
