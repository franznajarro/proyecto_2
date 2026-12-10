package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import pe.proyecto_2.model.Cliente;

public interface ClienteDao {
    List<Cliente> listar(String filtro);
    Optional<Cliente> buscarPorId(Long id);
    Optional<Cliente> buscarPorDocumento(String documento);
    void insertar(Cliente c);
    void actualizar(Cliente c);
}
