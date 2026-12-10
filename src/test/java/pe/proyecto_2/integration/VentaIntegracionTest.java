package pe.proyecto_2.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pe.proyecto_2.dao.CategoriaDao;
import pe.proyecto_2.dao.ClienteDao;
import pe.proyecto_2.dao.ProductoDao;
import pe.proyecto_2.model.ItemVenta;
import pe.proyecto_2.model.Producto;
import pe.proyecto_2.service.ProductoService;
import pe.proyecto_2.service.VentaService;

/**
 * Prueba de integración contra un MySQL 8 real en contenedor: valida las consultas SQL, la transacción de venta
 * y el bloqueo de filas. Se omite automáticamente si Docker no está disponible.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class VentaIntegracionTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    private static final String ADMIN = "admin@sportzone.pe";

    @Autowired VentaService ventaService;
    @Autowired ProductoService productoService;
    @Autowired ProductoDao productoDao;
    @Autowired ClienteDao clienteDao;
    @Autowired CategoriaDao categoriaDao;

    private Long crearProducto(String codigo, int stock) {
        Producto p = new Producto();
        p.setCategoriaId(categoriaDao.listarActivas().get(0).getId());
        p.setCodigo(codigo);
        p.setNombre("Producto " + codigo);
        p.setPrecio(new BigDecimal("100.00"));
        p.setStock(stock);
        p.setStockMinimo(1);
        productoService.guardar(p);
        return productoDao.buscarPorCodigo(codigo).orElseThrow().getId();
    }

    private Long consumidorFinal() {
        return clienteDao.buscarPorDocumento("00000000").orElseThrow().getId();
    }

    private int stock(Long id) {
        return productoDao.buscarPorId(id).orElseThrow().getStock();
    }

    @Test
    void losDatosInicialesSeCargaronAlArrancar() {
        assertTrue(clienteDao.buscarPorDocumento("00000000").isPresent());
        assertFalse(categoriaDao.listarActivas().isEmpty());
    }

    @Test
    void laVentaDescuentaElStockEnLaBaseDeDatos() {
        Long id = crearProducto("INT-1", 10);
        Long ventaId = ventaService.registrar(ADMIN, consumidorFinal(), List.of(new ItemVenta(id, 3)));
        assertNotNull(ventaId);
        assertEquals(7, stock(id));
        assertEquals(1, ventaService.detalle(ventaId).orElseThrow().getDetalles().size());
    }

    @Test
    void noSePuedeVenderMasDelStockYNoSeAlteraElInventario() {
        Long id = crearProducto("INT-2", 2);
        assertThrows(IllegalArgumentException.class,
            () -> ventaService.registrar(ADMIN, consumidorFinal(), List.of(new ItemVenta(id, 5))));
        assertEquals(2, stock(id));
    }

    @Test
    void dosVentasSimultaneasDelUltimoItemSoloConfirmanUna() throws Exception {
        Long id = crearProducto("INT-3", 1);
        Long cliente = consumidorFinal();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch salida = new CountDownLatch(1);
        Callable<Boolean> venta = () -> {
            salida.await();
            try {
                ventaService.registrar(ADMIN, cliente, List.of(new ItemVenta(id, 1)));
                return true;
            } catch (IllegalArgumentException e) {
                return false;
            }
        };
        Future<Boolean> a = pool.submit(venta);
        Future<Boolean> b = pool.submit(venta);
        salida.countDown();
        int exitos = (a.get(20, TimeUnit.SECONDS) ? 1 : 0) + (b.get(20, TimeUnit.SECONDS) ? 1 : 0);
        pool.shutdown();
        assertEquals(1, exitos, "Solo una venta debe confirmarse");
        assertEquals(0, stock(id), "El stock nunca debe quedar negativo");
    }
}
