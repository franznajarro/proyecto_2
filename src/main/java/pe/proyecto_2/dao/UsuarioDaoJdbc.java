package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pe.proyecto_2.model.Usuario;

@Repository
public class UsuarioDaoJdbc implements UsuarioDao {

    private static final String SELECT_BASE =
        "SELECT u.id_usuario, u.nombre, u.correo, u.password, u.estado, r.nombre AS rol "
      + "FROM usuario u JOIN rol r ON r.id_rol = u.id_rol ";

    private static final RowMapper<Usuario> MAPPER = (rs, i) -> {
        Usuario u = new Usuario();
        u.setId(rs.getLong("id_usuario"));
        u.setNombre(rs.getString("nombre"));
        u.setCorreo(rs.getString("correo"));
        u.setPassword(rs.getString("password"));
        u.setEstado(rs.getBoolean("estado"));
        u.setRolNombre(rs.getString("rol"));
        return u;
    };

    private final JdbcTemplate jdbc;

    public UsuarioDaoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Usuario> buscarPorCorreo(String correo) {
        // Consultas parametrizadas: previenen inyección SQL
        return jdbc.query(SELECT_BASE + "WHERE u.correo = ?", MAPPER, correo).stream().findFirst();
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return jdbc.query(SELECT_BASE + "WHERE u.id_usuario = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<Usuario> listar() {
        return jdbc.query(SELECT_BASE + "ORDER BY u.nombre", MAPPER);
    }

    @Override
    public void guardar(Usuario u) {
        jdbc.update("INSERT INTO usuario (id_rol, nombre, correo, password, estado) "
                  + "SELECT r.id_rol, ?, ?, ?, ? FROM rol r WHERE r.nombre = ?",
                  u.getNombre(), u.getCorreo(), u.getPassword(), u.getEstado(), u.getRolNombre());
    }

    @Override
    public void actualizar(Long id, String nombre, String rolNombre) {
        jdbc.update("UPDATE usuario SET nombre = ?, id_rol = (SELECT id_rol FROM rol WHERE nombre = ?) "
                  + "WHERE id_usuario = ?", nombre, rolNombre, id);
    }

    @Override
    public void cambiarEstado(Long id, boolean estado) {
        jdbc.update("UPDATE usuario SET estado = ? WHERE id_usuario = ?", estado, id);
    }
}
