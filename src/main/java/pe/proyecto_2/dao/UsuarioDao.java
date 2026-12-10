package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import pe.proyecto_2.model.Usuario;

/** Contrato DAO: la capa de servicio depende de esta interfaz, no de JDBC (SOLID - D). */
public interface UsuarioDao {
    Optional<Usuario> buscarPorCorreo(String correo);
    Optional<Usuario> buscarPorId(Long id);
    List<Usuario> listar();
    void guardar(Usuario usuario);
    void actualizar(Long id, String nombre, String rolNombre);
    void cambiarEstado(Long id, boolean estado);
}
