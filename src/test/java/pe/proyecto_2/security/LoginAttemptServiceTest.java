package pe.proyecto_2.security;

import static org.junit.jupiter.api.Assertions.*;

import com.google.common.base.Ticker;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Prueba de seguridad: defensa contra fuerza bruta en el login. */
class LoginAttemptServiceTest {

    /** Reloj controlable para simular el paso del tiempo sin esperar. */
    static class RelojFalso extends Ticker {
        private long nanos;
        @Override public long read() { return nanos; }
        void avanzarMinutos(long m) { nanos += TimeUnit.MINUTES.toNanos(m); }
    }

    private RelojFalso reloj;
    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        reloj = new RelojFalso();
        service = new LoginAttemptService(5, 15, reloj);
    }

    @Test
    void bloqueaDespuesDeCincoFallosSeguidos() {
        for (int i = 0; i < 4; i++) service.fallo("ana@x.pe");
        assertFalse(service.bloqueado("ana@x.pe"));
        service.fallo("ana@x.pe");
        assertTrue(service.bloqueado("ana@x.pe"));
    }

    @Test
    void noDistingueMayusculasNiEspacios() {
        for (int i = 0; i < 5; i++) service.fallo("  ANA@x.pe ");
        assertTrue(service.bloqueado("ana@x.pe"));
    }

    @Test
    void unLoginCorrectoReiniciaElContador() {
        for (int i = 0; i < 4; i++) service.fallo("ana@x.pe");
        service.exito("ana@x.pe");
        service.fallo("ana@x.pe");
        assertFalse(service.bloqueado("ana@x.pe"));
    }

    @Test
    void elBloqueoSeLevantaCuandoPasaElTiempo() {
        for (int i = 0; i < 5; i++) service.fallo("ana@x.pe");
        assertTrue(service.bloqueado("ana@x.pe"));
        reloj.avanzarMinutos(16);
        assertFalse(service.bloqueado("ana@x.pe"));
    }

    @Test
    void elBloqueoDeUnUsuarioNoAfectaAOtro() {
        for (int i = 0; i < 5; i++) service.fallo("ana@x.pe");
        assertFalse(service.bloqueado("luis@x.pe"));
    }
}
