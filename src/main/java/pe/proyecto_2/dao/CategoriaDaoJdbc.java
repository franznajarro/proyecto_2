package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pe.proyecto_2.model.Categoria;

@Repository
public class CategoriaDaoJdbc implements CategoriaDao {

    private static final String SEL = "SELECT id_categoria, nombre, estado FROM categoria ";
    private static final RowMapper<Categoria> MAPPER = (rs, i) -> {
        Categoria c = new Categoria();
        c.setId(rs.getLong("id_categoria"));
        c.setNombre(rs.getString("nombre"));
        c.setEstado(rs.getBoolean("estado"));
        return c;
    };

    private final JdbcTemplate jdbc;

    public CategoriaDaoJdbc(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override public List<Categoria> listar() { return jdbc.query(SEL + "ORDER BY nombre", MAPPER); }

    @Override public List<Categoria> listarActivas() {
        return jdbc.query(SEL + "WHERE estado = TRUE ORDER BY nombre", MAPPER);
    }

    @Override public Optional<Categoria> buscarPorId(Long id) {
        return jdbc.query(SEL + "WHERE id_categoria = ?", MAPPER, id).stream().findFirst();
    }

    @Override public Optional<Categoria> buscarPorNombre(String nombre) {
        return jdbc.query(SEL + "WHERE nombre = ?", MAPPER, nombre).stream().findFirst();
    }

    @Override public void insertar(Categoria c) {
        jdbc.update("INSERT INTO categoria (nombre, estado) VALUES (?, TRUE)", c.getNombre());
    }

    @Override public void actualizar(Categoria c) {
        jdbc.update("UPDATE categoria SET nombre = ? WHERE id_categoria = ?", c.getNombre(), c.getId());
    }

    @Override public void cambiarEstado(Long id, boolean estado) {
        jdbc.update("UPDATE categoria SET estado = ? WHERE id_categoria = ?", estado, id);
    }
}
