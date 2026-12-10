package pe.proyecto_2.dao;

import java.util.List;
import java.util.Optional;
import pe.proyecto_2.model.Producto;

public interface ProductoDao {
    List<Producto> listar(String filtro);
    List<Producto> listarVendibles();
    List<Producto> listarBajoStock();
    Optional<Producto> buscarPorId(Long id);
    /** SELECT ... FOR UPDATE: bloquea la fila dentro de la transacción de venta. */
    Optional<Producto> buscarPorIdBloqueando(Long id);
    Optional<Producto> buscarPorCodigo(String codigo);
    void insertar(Producto p);
    void actualizar(Producto p);
    void cambiarEstado(Long id, boolean estado);
    /** Devuelve filas afectadas (1 si había stock suficiente, 0 si no). */
    int descontarStock(Long id, int cantidad);
    int stockTotal();
    int contarActivos();
    int contarBajoStock();
}
