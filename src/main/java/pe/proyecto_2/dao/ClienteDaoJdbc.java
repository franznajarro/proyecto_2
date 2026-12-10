package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pe.proyecto_2.model.Cliente;

@Repository
public class ClienteDaoJdbc implements ClienteDao {

    private static final String SEL = "SELECT id_cliente, documento, nombres, telefono, correo FROM cliente ";
    private static final RowMapper<Cliente> MAPPER = (rs, i) -> {
        Cliente c = new Cliente();
        c.setId(rs.getLong("id_cliente"));
        c.setDocumento(rs.getString("documento"));
        c.setNombres(rs.getString("nombres"));
        c.setTelefono(rs.getString("telefono"));
        c.setCorreo(rs.getString("correo"));
        return c;
    };

    private final JdbcTemplate jdbc;

    public ClienteDaoJdbc(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public List<Cliente> listar(String filtro) {
        if (filtro == null || filtro.isBlank()) return jdbc.query(SEL + "ORDER BY nombres", MAPPER);
        String like = "%" + filtro.trim() + "%";
        return jdbc.query(SEL + "WHERE nombres LIKE ? OR documento LIKE ? ORDER BY nombres", MAPPER, like, like);
    }

    @Override public Optional<Cliente> buscarPorId(Long id) {
        return jdbc.query(SEL + "WHERE id_cliente = ?", MAPPER, id).stream().findFirst();
    }

    @Override public Optional<Cliente> buscarPorDocumento(String documento) {
        return jdbc.query(SEL + "WHERE documento = ?", MAPPER, documento).stream().findFirst();
    }

    @Override public void insertar(Cliente c) {
        jdbc.update("INSERT INTO cliente (documento, nombres, telefono, correo) VALUES (?, ?, ?, ?)",
                    c.getDocumento(), c.getNombres(), c.getTelefono(), c.getCorreo());
    }

    @Override public void actualizar(Cliente c) {
        jdbc.update("UPDATE cliente SET documento = ?, nombres = ?, telefono = ?, correo = ? WHERE id_cliente = ?",
                    c.getDocumento(), c.getNombres(), c.getTelefono(), c.getCorreo(), c.getId());
    }
}
