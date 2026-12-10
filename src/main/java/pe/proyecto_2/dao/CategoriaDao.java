package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import pe.proyecto_2.model.Categoria;

public interface CategoriaDao {
    List<Categoria> listar();
    List<Categoria> listarActivas();
    Optional<Categoria> buscarPorId(Long id);
    Optional<Categoria> buscarPorNombre(String nombre);
    void insertar(Categoria c);
    void actualizar(Categoria c);
    void cambiarEstado(Long id, boolean estado);
}
