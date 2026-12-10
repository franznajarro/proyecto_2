package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pe.proyecto_2.model.Producto;

@Repository
public class ProductoDaoJdbc implements ProductoDao {

    private static final String SEL =
        "SELECT p.id_producto, p.id_categoria, c.nombre AS categoria, p.codigo, p.nombre, "
      + "p.precio, p.stock, p.stock_minimo, p.estado "
      + "FROM producto p JOIN categoria c ON c.id_categoria = p.id_categoria ";

    private static final RowMapper<Producto> MAPPER = (rs, i) -> {
        Producto p = new Producto();
        p.setId(rs.getLong("id_producto"));
        p.setCategoriaId(rs.getLong("id_categoria"));
        p.setCategoriaNombre(rs.getString("categoria"));
        p.setCodigo(rs.getString("codigo"));
        p.setNombre(rs.getString("nombre"));
        p.setPrecio(rs.getBigDecimal("precio"));
        p.setStock(rs.getInt("stock"));
        p.setStockMinimo(rs.getInt("stock_minimo"));
        p.setEstado(rs.getBoolean("estado"));
        return p;
    };

    private final JdbcTemplate jdbc;

    public ProductoDaoJdbc(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public List<Producto> listar(String filtro) {
        if (filtro == null || filtro.isBlank()) {
            return jdbc.query(SEL + "ORDER BY p.nombre", MAPPER);
        }
        String like = "%" + filtro.trim() + "%";
        return jdbc.query(SEL + "WHERE p.nombre LIKE ? OR p.codigo LIKE ? ORDER BY p.nombre", MAPPER, like, like);
    }

    @Override
    public List<Producto> listarVendibles() {
        return jdbc.query(SEL + "WHERE p.estado = TRUE AND p.stock > 0 ORDER BY p.nombre", MAPPER);
    }

    @Override
    public List<Producto> listarBajoStock() {
        return jdbc.query(SEL + "WHERE p.estado = TRUE AND p.stock <= p.stock_minimo ORDER BY p.stock", MAPPER);
    }

    @Override
    public Optional<Producto> buscarPorId(Long id) {
        return jdbc.query(SEL + "WHERE p.id_producto = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Producto> buscarPorIdBloqueando(Long id) {
        return jdbc.query(SEL + "WHERE p.id_producto = ? FOR UPDATE", MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<Producto> buscarPorCodigo(String codigo) {
        return jdbc.query(SEL + "WHERE p.codigo = ?", MAPPER, codigo).stream().findFirst();
    }

    @Override
    public void insertar(Producto p) {
        jdbc.update("INSERT INTO producto (id_categoria, codigo, nombre, precio, stock, stock_minimo, estado) "
                  + "VALUES (?, ?, ?, ?, ?, ?, TRUE)",
                  p.getCategoriaId(), p.getCodigo(), p.getNombre(), p.getPrecio(), p.getStock(), p.getStockMinimo());
    }

    @Override
    public void actualizar(Producto p) {
        jdbc.update("UPDATE producto SET id_categoria = ?, codigo = ?, nombre = ?, precio = ?, "
                  + "stock = ?, stock_minimo = ? WHERE id_producto = ?",
                  p.getCategoriaId(), p.getCodigo(), p.getNombre(), p.getPrecio(),
                  p.getStock(), p.getStockMinimo(), p.getId());
    }

    @Override
    public void cambiarEstado(Long id, boolean estado) {
        jdbc.update("UPDATE producto SET estado = ? WHERE id_producto = ?", estado, id);
    }

    @Override
    public int descontarStock(Long id, int cantidad) {
        // La condición stock >= ? impide stock negativo incluso con concurrencia
        return jdbc.update("UPDATE producto SET stock = stock - ? WHERE id_producto = ? AND stock >= ?",
                           cantidad, id, cantidad);
    }

    @Override
    public int stockTotal() {
        Integer r = jdbc.queryForObject("SELECT COALESCE(SUM(stock), 0) FROM producto WHERE estado = TRUE", Integer.class);
        return r == null ? 0 : r;
    }

    @Override
    public int contarActivos() {
        Integer r = jdbc.queryForObject("SELECT COUNT(*) FROM producto WHERE estado = TRUE", Integer.class);
        return r == null ? 0 : r;
    }

    @Override
    public int contarBajoStock() {
        Integer r = jdbc.queryForObject(
            "SELECT COUNT(*) FROM producto WHERE estado = TRUE AND stock <= stock_minimo", Integer.class);
        return r == null ? 0 : r;
    }
}
