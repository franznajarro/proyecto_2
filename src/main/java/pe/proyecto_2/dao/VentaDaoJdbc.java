package pe.proyecto_2.dao;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import pe.proyecto_2.model.DetalleVenta;
import pe.proyecto_2.model.Venta;

@Repository
public class VentaDaoJdbc implements VentaDao {

    private static final String SEL =
        "SELECT v.id_venta, v.fecha, v.subtotal, v.igv, v.total, v.estado, "
      + "u.nombre AS usuario, c.nombres AS cliente, c.documento "
      + "FROM venta v JOIN usuario u ON u.id_usuario = v.id_usuario "
      + "JOIN cliente c ON c.id_cliente = v.id_cliente ";

    private static final RowMapper<Venta> MAPPER = (rs, i) -> {
        Venta v = new Venta();
        v.setId(rs.getLong("id_venta"));
        v.setFecha(rs.getTimestamp("fecha").toLocalDateTime());
        v.setSubtotal(rs.getBigDecimal("subtotal"));
        v.setIgv(rs.getBigDecimal("igv"));
        v.setTotal(rs.getBigDecimal("total"));
        v.setEstado(rs.getString("estado"));
        v.setUsuarioNombre(rs.getString("usuario"));
        v.setClienteNombres(rs.getString("cliente"));
        v.setClienteDocumento(rs.getString("documento"));
        return v;
    };

    private static final RowMapper<DetalleVenta> DET_MAPPER = (rs, i) -> {
        DetalleVenta d = new DetalleVenta();
        d.setId(rs.getLong("id_detalle"));
        d.setProductoId(rs.getLong("id_producto"));
        d.setProductoCodigo(rs.getString("codigo"));
        d.setProductoNombre(rs.getString("nombre"));
        d.setCantidad(rs.getInt("cantidad"));
        d.setPrecioUnitario(rs.getBigDecimal("precio_unitario"));
        d.setSubtotal(rs.getBigDecimal("subtotal"));
        return d;
    };

    private final JdbcTemplate jdbc;

    public VentaDaoJdbc(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public Long insertar(Venta v, Long usuarioId, Long clienteId) {
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                "INSERT INTO venta (id_usuario, id_cliente, fecha, subtotal, igv, total, estado) "
              + "VALUES (?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, usuarioId);
            ps.setLong(2, clienteId);
            ps.setTimestamp(3, Timestamp.valueOf(v.getFecha()));
            ps.setBigDecimal(4, v.getSubtotal());
            ps.setBigDecimal(5, v.getIgv());
            ps.setBigDecimal(6, v.getTotal());
            ps.setString(7, v.getEstado());
            return ps;
        }, kh);
        Number key = kh.getKey();
        if (key == null) throw new IllegalStateException("No se obtuvo el id de la venta");
        return key.longValue();
    }

    @Override
    public void insertarDetalle(Long ventaId, DetalleVenta d) {
        jdbc.update("INSERT INTO detalle_venta (id_venta, id_producto, cantidad, precio_unitario, subtotal) "
                  + "VALUES (?, ?, ?, ?, ?)",
                  ventaId, d.getProductoId(), d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal());
    }

    @Override
    public List<Venta> listar(LocalDate desde, LocalDate hasta) {
        return jdbc.query(SEL + "WHERE v.fecha >= ? AND v.fecha < ? ORDER BY v.fecha DESC", MAPPER,
                Timestamp.valueOf(desde.atStartOfDay()), Timestamp.valueOf(hasta.plusDays(1).atStartOfDay()));
    }

    @Override
    public Optional<Venta> buscarPorId(Long id) {
        return jdbc.query(SEL + "WHERE v.id_venta = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<DetalleVenta> detalles(Long ventaId) {
        return jdbc.query("SELECT d.id_detalle, d.id_producto, p.codigo, p.nombre, d.cantidad, "
                        + "d.precio_unitario, d.subtotal FROM detalle_venta d "
                        + "JOIN producto p ON p.id_producto = d.id_producto WHERE d.id_venta = ? ORDER BY d.id_detalle",
                        DET_MAPPER, ventaId);
    }

    @Override
    public BigDecimal totalDesde(LocalDateTime desde) {
        BigDecimal r = jdbc.queryForObject(
            "SELECT COALESCE(SUM(total), 0) FROM venta WHERE fecha >= ? AND estado = 'COMPLETADA'",
            BigDecimal.class, Timestamp.valueOf(desde));
        return r == null ? BigDecimal.ZERO : r;
    }

    @Override
    public Map<LocalDate, BigDecimal> ventasPorDia(LocalDate desde) {
        Map<LocalDate, BigDecimal> mapa = new LinkedHashMap<>();
        jdbc.query("SELECT DATE(fecha) AS dia, SUM(total) AS total FROM venta "
                 + "WHERE fecha >= ? AND estado = 'COMPLETADA' GROUP BY DATE(fecha) ORDER BY dia",
                 rs -> { mapa.put(rs.getDate("dia").toLocalDate(), rs.getBigDecimal("total")); },
                 Timestamp.valueOf(desde.atStartOfDay()));
        return mapa;
    }
}
