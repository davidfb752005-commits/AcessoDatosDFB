package com.dfb.aad.repository;

import com.dfb.aad.model.Sale;
import com.dfb.aad.model.SaleDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Types;
import java.util.List;

@Repository
public class SaleRepository implements CrudRepository<Sale, Integer> {

    private final JdbcTemplate jdbcTemplate;
    private final SimpleJdbcCall calculateTotalCall;

    private final RowMapper<Sale> mapper = (rs, rowNum) -> Sale.builder()
            .id(rs.getInt("id_venta"))
            .storeId(rs.getInt("id_tienda"))
            .saleDate(rs.getTimestamp("fecha_venta").toLocalDateTime())
            .total(rs.getBigDecimal("total"))
            .build();

    public SaleRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.calculateTotalCall = new SimpleJdbcCall(jdbcTemplate)
                .withSchemaName("public")
                .withFunctionName("calcular_total_ventas_tienda")
                .withoutProcedureColumnMetaDataAccess()
                .declareParameters(new SqlParameter("p_id_tienda", Types.INTEGER));
    }

    @Override
    public Sale create(Sale sale) {
        return createHeader(sale);
    }

    public Sale createHeader(Sale sale) {
        String sql = "INSERT INTO venta (id_tienda, fecha_venta, total) VALUES (?, COALESCE(?, CURRENT_TIMESTAMP), ?)";
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, sale.storeId());
            if (sale.saleDate() == null) ps.setTimestamp(2, null);
            else ps.setTimestamp(2, java.sql.Timestamp.valueOf(sale.saleDate()));
            ps.setBigDecimal(3, sale.total());
            return ps;
        }, keys);
        Number key = keys.getKey();
        if (key == null) throw new IllegalStateException("PostgreSQL no devolvió el ID de la venta");
        return Sale.builder().id(key.intValue()).storeId(sale.storeId())
                .saleDate(sale.saleDate()).total(sale.total()).build();
    }

    public void createDetail(Integer saleId, SaleDetail detail) {
        jdbcTemplate.update("INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario) VALUES (?, ?, ?, ?)",
                saleId, detail.productId(), detail.quantity(), detail.unitPrice());
    }

    @Override
    public Sale findById(Integer id) {
        return jdbcTemplate.query("SELECT id_venta, id_tienda, fecha_venta, total FROM venta WHERE id_venta = ?",
                mapper, id).stream().findFirst().orElse(null);
    }

    @Override
    public List<Sale> findAll() {
        return jdbcTemplate.query("SELECT id_venta, id_tienda, fecha_venta, total FROM venta ORDER BY id_venta", mapper);
    }

    @Override
    public boolean update(Sale sale) {
        return jdbcTemplate.update("UPDATE venta SET id_tienda=?, fecha_venta=COALESCE(?, fecha_venta), total=? WHERE id_venta=?",
                sale.storeId(), sale.saleDate() == null ? null : java.sql.Timestamp.valueOf(sale.saleDate()),
                sale.total(), sale.id()) > 0;
    }

    @Override
    public boolean delete(Integer id) {
        return jdbcTemplate.update("DELETE FROM venta WHERE id_venta=?", id) > 0;
    }

    public BigDecimal calculateTotalSalesByStore(Integer storeId) {
        BigDecimal result = calculateTotalCall.executeFunction(BigDecimal.class, storeId);
        return result == null ? BigDecimal.ZERO : result;
    }

    public int countDetails(Integer saleId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM detalle_venta WHERE id_venta=?", Integer.class, saleId);
        return count == null ? 0 : count;
    }
}
