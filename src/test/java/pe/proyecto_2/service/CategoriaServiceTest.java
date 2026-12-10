package pe.proyecto_2.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.proyecto_2.dao.CategoriaDao;
import pe.proyecto_2.model.Categoria;

class CategoriaServiceTest {

    private CategoriaDao dao;
    private CategoriaService service;

    @BeforeEach
    void setUp() {
        dao = mock(CategoriaDao.class);
        service = new CategoriaService(dao);
        when(dao.buscarPorNombre(any())).thenReturn(Optional.empty());
    }

    private Categoria categoria(String nombre) {
        Categoria c = new Categoria();
        c.setNombre(nombre);
        return c;
    }

    @Test
    void creaCategoriaNueva() {
        Categoria c = categoria("  Calzado ");
        service.guardar(c);
        assertEquals("Calzado", c.getNombre());
        verify(dao).insertar(c);
    }

    @Test
    void rechazaNombreVacio() {
        assertThrows(IllegalArgumentException.class, () -> service.guardar(categoria("   ")));
        verify(dao, never()).insertar(any());
    }

    @Test
    void rechazaNombreDuplicado() {
        Categoria otra = categoria("Calzado");
        otra.setId(9L);
        when(dao.buscarPorNombre("Calzado")).thenReturn(Optional.of(otra));
        assertThrows(IllegalArgumentException.class, () -> service.guardar(categoria("Calzado")));
    }

    @Test
    void actualizaCategoriaExistenteSinChocarConSuPropioNombre() {
        Categoria c = categoria("Calzado");
        c.setId(9L);
        when(dao.buscarPorNombre("Calzado")).thenReturn(Optional.of(c));
        when(dao.buscarPorId(9L)).thenReturn(Optional.of(c));
        service.guardar(c);
        verify(dao).actualizar(c);
    }

    @Test
    void noCambiaEstadoDeCategoriaInexistente() {
        when(dao.buscarPorId(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.cambiarEstado(99L, false));
        verify(dao, never()).cambiarEstado(anyLong(), anyBoolean());
    }
}
