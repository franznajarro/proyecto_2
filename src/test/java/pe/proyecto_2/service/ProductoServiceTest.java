package pe.proyecto_2.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.proyecto_2.dao.CategoriaDao;
import pe.proyecto_2.dao.ProductoDao;
import pe.proyecto_2.model.Categoria;
import pe.proyecto_2.model.Producto;

class ProductoServiceTest {

    private ProductoDao productoDao;
    private CategoriaDao categoriaDao;
    private ProductoService service;

    @BeforeEach
    void setUp() {
        productoDao = mock(ProductoDao.class);
        categoriaDao = mock(CategoriaDao.class);
        service = new ProductoService(productoDao, categoriaDao);
        Categoria c = new Categoria();
        c.setId(1L);
        c.setEstado(true);
        when(categoriaDao.buscarPorId(1L)).thenReturn(Optional.of(c));
        when(productoDao.buscarPorCodigo(any())).thenReturn(Optional.empty());
    }

    private Producto valido() {
        Producto p = new Producto();
        p.setCategoriaId(1L);
        p.setCodigo(" sku-001 ");
        p.setNombre("Zapatillas Running");
        p.setPrecio(new BigDecimal("129.9"));
        p.setStock(10);
        p.setStockMinimo(5);
        return p;
    }

    @Test
    void guardaNormalizandoCodigoYPrecio() {
        Producto p = valido();
        service.guardar(p);
        assertEquals("SKU-001", p.getCodigo());
        assertEquals(new BigDecimal("129.90"), p.getPrecio());
        verify(productoDao).insertar(p);
    }

    @Test
    void rechazaPrecioCeroONegativo() {
        Producto p = valido();
        p.setPrecio(BigDecimal.ZERO);
        assertThrows(IllegalArgumentException.class, () -> service.guardar(p));
        verify(productoDao, never()).insertar(any());
    }

    @Test
    void rechazaStockNegativo() {
        Producto p = valido();
        p.setStock(-1);
        assertThrows(IllegalArgumentException.class, () -> service.guardar(p));
    }

    @Test
    void rechazaCodigoDuplicado() {
        Producto existente = new Producto();
        existente.setId(99L);
        when(productoDao.buscarPorCodigo("SKU-001")).thenReturn(Optional.of(existente));
        assertThrows(IllegalArgumentException.class, () -> service.guardar(valido()));
    }

    @Test
    void estadoDeStockSegunMinimo() {
        Producto p = valido();
        p.setStock(0);
        assertEquals("AGOTADO", p.getEstadoStock());
        p.setStock(5);
        assertEquals("BAJO", p.getEstadoStock());
        p.setStock(6);
        assertEquals("SUFICIENTE", p.getEstadoStock());
    }
}
