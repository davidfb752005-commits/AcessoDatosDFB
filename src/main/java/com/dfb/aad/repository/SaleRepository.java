
package com.dfb.aad.repository;

import com.dfb.aad.model.Sale;
import com.dfb.aad.model.SaleDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;

@Repository
public class SaleRepository implements CrudRepository<Sale, Integer> {

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcCall calculateTotalCall;

    private final RowMapper<Sale> rowMapper = (rs, rowNum) ->
            Sale.builder()
                    .id(rs.getInt("id_venta"))
                    .storeId(rs.getInt("id_tienda"))
                    .saleDate(rs.getTimestamp("fecha_venta").toLocalDateTime())
                    .total(rs.getBigDecimal("total"))
                    .build();

    public SaleRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;

        this.calculateTotalCall = new SimpleJdbcCall(jdbcTemplate)
                .withSchemaName("public")
                .withFunctionName("calcular_total_ventas_tienda");
    }

    public BigDecimal calculateTotalSalesByStore(Integer storeId) {
        return calculateTotalCall.executeFunction(
                BigDecimal.class,
                storeId
        );
    }

    public Sale createHeader(Sale sale) {
        String sql = """
                INSERT INTO venta (id_tienda, fecha_venta, total)
                VALUES (?, COALESCE(?, CURRENT_TIMESTAMP), ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    new String[]{"id_venta"}
            );

            ps.setInt(1, sale.storeId());

            if (sale.saleDate() != null) {
                ps.setTimestamp(2, Timestamp.valueOf(sale.saleDate()));
            } else {
                ps.setTimestamp(2, null);
            }

            ps.setBigDecimal(3, sale.total());

            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        return findById(key.intValue());
    }

    public void createDetail(SaleDetail detail) {
        String sql = """
                INSERT INTO detalle_venta
                (id_venta, id_producto, cantidad, precio_unitario)
                VALUES (?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                detail.saleId(),
                detail.productId(),
                detail.quantity(),
                detail.unitPrice()
        );
    }

    public int countDetails(Integer saleId) {
        String sql = """
                SELECT COUNT(*)
                FROM detalle_venta
                WHERE id_venta = ?
                """;

        Integer count = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                saleId
        );

        return count == null ? 0 : count;
    }

    @Override
    public Sale create(Sale sale) {
        return createHeader(sale);
    }

    @Override
    public Sale findById(Integer id) {
        String sql = "SELECT * FROM venta WHERE id_venta = ?";

        List<Sale> sales = jdbcTemplate.query(sql, rowMapper, id);

        return sales.stream().findFirst().orElse(null);
    }

    @Override
    public List<Sale> findAll() {
        String sql = "SELECT * FROM venta ORDER BY id_venta";

        return jdbcTemplate.query(sql, rowMapper);
    }

    @Override
    public boolean update(Sale sale) {
        String sql = """
                UPDATE venta
                SET id_tienda = ?, fecha_venta = ?, total = ?
                WHERE id_venta = ?
                """;

        return jdbcTemplate.update(
                sql,
                sale.storeId(),
                Timestamp.valueOf(sale.saleDate()),
                sale.total(),
                sale.id()
        ) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        String sql = "DELETE FROM venta WHERE id_venta = ?";

        return jdbcTemplate.update(sql, id) > 0;
    }
}
