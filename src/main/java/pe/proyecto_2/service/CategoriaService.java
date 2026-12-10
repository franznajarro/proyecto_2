package pe.proyecto_2.service;

import com.google.common.base.Preconditions;
import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.proyecto_2.dao.CategoriaDao;
import pe.proyecto_2.model.Categoria;

/** RF-05: registrar, editar y desactivar categorías. */
@Service
public class CategoriaService {

    private static final Logger log = LoggerFactory.getLogger(CategoriaService.class);
    private final CategoriaDao dao;

    public CategoriaService(CategoriaDao dao) { this.dao = dao; }

    public List<Categoria> listar() { return dao.listar(); }
    public List<Categoria> listarActivas() { return dao.listarActivas(); }
    public Optional<Categoria> buscar(Long id) { return dao.buscarPorId(id); }

    public void guardar(Categoria c) {
        String nombre = StringUtils.trim(c.getNombre());
        Preconditions.checkArgument(StringUtils.isNotBlank(nombre), "El nombre de la categoría es obligatorio");
        Preconditions.checkArgument(nombre.length() <= 80, "El nombre no puede superar 80 caracteres");
        Preconditions.checkArgument(
            dao.buscarPorNombre(nombre).filter(x -> !x.getId().equals(c.getId())).isEmpty(),
            "Ya existe una categoría con ese nombre");
        c.setNombre(nombre);
        if (c.getId() == null) {
            dao.insertar(c);
            log.info("Categoría creada: {}", nombre);
        } else {
            Preconditions.checkArgument(dao.buscarPorId(c.getId()).isPresent(), "La categoría no existe");
            dao.actualizar(c);
            log.info("Categoría actualizada: {}", nombre);
        }
    }

    public void cambiarEstado(Long id, boolean activo) {
        Preconditions.checkArgument(dao.buscarPorId(id).isPresent(), "La categoría no existe");
        dao.cambiarEstado(id, activo);
        log.info("Categoría {} {}", id, activo ? "activada" : "desactivada");
    }
}
