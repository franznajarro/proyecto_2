package pe.proyecto_2.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import pe.proyecto_2.config.Metricas;
import pe.proyecto_2.dao.ClienteDao;
import pe.proyecto_2.dao.ProductoDao;
import pe.proyecto_2.dao.UsuarioDao;
import pe.proyecto_2.dao.VentaDao;
import pe.proyecto_2.model.*;

/** Pruebas de las reglas de negocio de la venta (CU-06): enfoque TDD. */
class VentaServiceTest {

    private VentaDao ventaDao;
    private ProductoDao productoDao;
    private ClienteDao clienteDao;
    private UsuarioDao usuarioDao;
    private VentaService service;

    @BeforeEach
    void setUp() {
        ventaDao = mock(VentaDao.class);
        productoDao = mock(ProductoDao.class);
        clienteDao = mock(ClienteDao.class);
        usuarioDao = mock(UsuarioDao.class);
        service = new VentaService(ventaDao, productoDao, clienteDao, usuarioDao, new BigDecimal("0.18"),
                new Metricas(new SimpleMeterRegistry()));

        Usuario u = new Usuario();
        u.setId(1L);
        when(usuarioDao.buscarPorCorreo("v@sportzone.pe")).thenReturn(Optional.of(u));
        Cliente c = new Cliente();
        c.setId(1L);
        when(clienteDao.buscarPorId(1L)).thenReturn(Optional.of(c));
        when(ventaDao.insertar(any(), anyLong(), anyLong())).thenReturn(10L);
        when(productoDao.descontarStock(anyLong(), anyInt())).thenReturn(1);
    }

    private Producto producto(long id, String precio, int stock, boolean activo) {
        Producto p = new Producto();
        p.setId(id);
        p.setCodigo("SKU-" + id);
        p.setNombre("Producto " + id);
        p.setPrecio(new BigDecimal(precio));
        p.setStock(stock);
        p.setStockMinimo(5);
        p.setEstado(activo);
        when(productoDao.buscarPorIdBloqueando(id)).thenReturn(Optional.of(p));
        return p;
    }

    @Test
    void calculaSubtotalIgvYTotalEnElServidor() {
        producto(1L, "100.00", 10, true);
        Long id = service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, 2)));

        assertEquals(10L, id);
        ArgumentCaptor<Venta> cap = ArgumentCaptor.forClass(Venta.class);
        verify(ventaDao).insertar(cap.capture(), eq(1L), eq(1L));
        assertEquals(new BigDecimal("200.00"), cap.getValue().getSubtotal());
        assertEquals(new BigDecimal("36.00"), cap.getValue().getIgv());
        assertEquals(new BigDecimal("236.00"), cap.getValue().getTotal());
    }

    @Test
    void descuentaElStockAlConfirmarLaVenta() {
        producto(1L, "50.00", 10, true);
        service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, 3)));
        verify(productoDao).descontarStock(1L, 3);
    }

    @Test
    void consolidaLineasRepetidasDelMismoProducto() {
        producto(1L, "10.00", 10, true);
        service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, 2), new ItemVenta(1L, 3)));
        verify(productoDao).descontarStock(1L, 5);
        verify(ventaDao, times(1)).insertarDetalle(eq(10L), any());
    }

    @Test
    void rechazaStockInsuficienteYNoGuardaNada() {
        producto(1L, "10.00", 2, true);
        assertThrows(IllegalArgumentException.class,
            () -> service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, 5))));
        verify(ventaDao, never()).insertar(any(), anyLong(), anyLong());
        verify(productoDao, never()).descontarStock(anyLong(), anyInt());
    }

    @Test
    void rechazaCantidadCeroONegativa() {
        producto(1L, "10.00", 10, true);
        assertThrows(IllegalArgumentException.class,
            () -> service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, 0))));
        assertThrows(IllegalArgumentException.class,
            () -> service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, -1))));
    }

    @Test
    void rechazaProductoInactivo() {
        producto(1L, "10.00", 10, false);
        assertThrows(IllegalArgumentException.class,
            () -> service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, 1))));
    }

    @Test
    void rechazaVentaSinProductos() {
        assertThrows(IllegalArgumentException.class,
            () -> service.registrar("v@sportzone.pe", 1L, List.of()));
    }

    @Test
    void fallaSiNoSePuedeDescontarStock() {
        producto(1L, "10.00", 10, true);
        when(productoDao.descontarStock(1L, 1)).thenReturn(0);
        assertThrows(IllegalStateException.class,
            () -> service.registrar("v@sportzone.pe", 1L, List.of(new ItemVenta(1L, 1))));
    }
}
