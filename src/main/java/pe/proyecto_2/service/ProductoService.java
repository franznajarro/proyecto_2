package pe.proyecto_2.service;

import com.google.common.base.Preconditions;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.proyecto_2.dao.CategoriaDao;
import pe.proyecto_2.dao.ProductoDao;
import pe.proyecto_2.model.Producto;

/** RF-04 (productos) y RF-06 (inventario). */
@Service
public class ProductoService {

    private static final Logger log = LoggerFactory.getLogger(ProductoService.class);

    private final ProductoDao productoDao;
    private final CategoriaDao categoriaDao;

    public ProductoService(ProductoDao productoDao, CategoriaDao categoriaDao) {
        this.productoDao = productoDao;
        this.categoriaDao = categoriaDao;
    }

    public List<Producto> listar(String filtro) { return productoDao.listar(filtro); }
    public Optional<Producto> buscar(Long id) { return productoDao.buscarPorId(id); }

    /** Inventario: solo productos activos; opcionalmente solo los que están en alerta. */
    public List<Producto> inventario(boolean soloAlertas) {
        return productoDao.listar(null).stream()
            .filter(p -> Boolean.TRUE.equals(p.getEstado()))
            .filter(p -> !soloAlertas || !"SUFICIENTE".equals(p.getEstadoStock()))
            .collect(Collectors.toList());
    }

    public void guardar(Producto p) {
        Preconditions.checkArgument(p.getCategoriaId() != null, "Seleccione una categoría");
        Preconditions.checkArgument(categoriaDao.buscarPorId(p.getCategoriaId())
                .filter(c -> Boolean.TRUE.equals(c.getEstado())).isPresent(),
                "La categoría no existe o está inactiva");

        String codigo = StringUtils.upperCase(StringUtils.trim(p.getCodigo()));
        String nombre = StringUtils.trim(p.getNombre());
        Preconditions.checkArgument(StringUtils.isNotBlank(codigo) && codigo.length() <= 30,
                "El código es obligatorio (máx. 30 caracteres)");
        Preconditions.checkArgument(StringUtils.isNotBlank(nombre) && nombre.length() <= 120,
                "El nombre es obligatorio (máx. 120 caracteres)");
        Preconditions.checkArgument(p.getPrecio() != null && p.getPrecio().signum() > 0,
                "El precio debe ser mayor a 0");
        Preconditions.checkArgument(p.getStock() != null && p.getStock() >= 0, "El stock no puede ser negativo");
        Preconditions.checkArgument(p.getStockMinimo() != null && p.getStockMinimo() >= 0,
                "El stock mínimo no puede ser negativo");
        Preconditions.checkArgument(
            productoDao.buscarPorCodigo(codigo).filter(x -> !x.getId().equals(p.getId())).isEmpty(),
            "Ya existe un producto con el código %s", codigo);

        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setPrecio(p.getPrecio().setScale(2, RoundingMode.HALF_UP));

        if (p.getId() == null) {
            productoDao.insertar(p);
            log.info("Producto creado: {} - {}", codigo, nombre);
        } else {
            Preconditions.checkArgument(productoDao.buscarPorId(p.getId()).isPresent(), "El producto no existe");
            productoDao.actualizar(p);
            log.info("Producto actualizado: {} - {}", codigo, nombre);
        }
    }

    public void cambiarEstado(Long id, boolean activo) {
        Preconditions.checkArgument(productoDao.buscarPorId(id).isPresent(), "El producto no existe");
        productoDao.cambiarEstado(id, activo);
        log.info("Producto {} {}", id, activo ? "activado" : "desactivado");
    }
}
