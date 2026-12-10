package pe.proyecto_2.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * Métricas de negocio y seguridad (Criterio 3). Se exponen en /actuator/prometheus con el prefijo proyecto2_.
 * Centralizarlas aquí evita repartir nombres de métricas por todo el código.
 */
@Component
public class Metricas {

    private final MeterRegistry registry;
    private final Counter ventasRegistradas;
    private final Counter stockInsuficiente;
    private final Counter loginExitosos;
    private final Counter loginFallidos;
    private final DistributionSummary montoVentas;
    private final Timer tiempoVenta;

    public Metricas(MeterRegistry registry) {
        this.registry = registry;
        this.ventasRegistradas = Counter.builder("proyecto2.ventas.registradas")
            .description("Ventas confirmadas").register(registry);
        this.stockInsuficiente = Counter.builder("proyecto2.ventas.stock_insuficiente")
            .description("Intentos de venta rechazados por falta de stock").register(registry);
        this.loginExitosos = Counter.builder("proyecto2.login.exitosos")
            .description("Inicios de sesión correctos").register(registry);
        this.loginFallidos = Counter.builder("proyecto2.login.fallidos")
            .description("Inicios de sesión con credenciales incorrectas").register(registry);
        this.montoVentas = DistributionSummary.builder("proyecto2.ventas.monto")
            .baseUnit("soles").description("Total (con IGV) de cada venta").register(registry);
        this.tiempoVenta = Timer.builder("proyecto2.ventas.duracion")
            .description("Tiempo de registro de una venta (validación, guardado y descuento de stock)")
            .publishPercentileHistogram().register(registry);
    }

    public Timer.Sample iniciarVenta() { return Timer.start(registry); }
    public void finalizarVenta(Timer.Sample muestra) { muestra.stop(tiempoVenta); }

    public void ventaRegistrada(BigDecimal total) {
        ventasRegistradas.increment();
        montoVentas.record(total.doubleValue());
    }

    public void stockInsuficiente() { stockInsuficiente.increment(); }
    public void loginExitoso() { loginExitosos.increment(); }
    public void loginFallido() { loginFallidos.increment(); }

    public void excelExportado(String tipo) {
        Counter.builder("proyecto2.reportes.excel").tag("tipo", tipo)
            .description("Reportes exportados a Excel").register(registry).increment();
    }
}
