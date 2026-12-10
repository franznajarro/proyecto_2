package pe.proyecto_2.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Prueba de seguridad: un usuario no debe poder falsificar líneas en los logs (CWE-117). */
class LogsTest {

    @Test
    void neutralizaSaltosDeLinea() {
        String limpio = Logs.limpio("ana@x.pe\nLogin exitoso: usuario=admin");
        assertFalse(limpio.contains("\n"));
        assertFalse(limpio.contains("\r"));
    }

    @Test
    void limitaLaLongitud() {
        assertTrue(Logs.limpio("a".repeat(500)).length() <= 100);
    }

    @Test
    void aceptaNulos() {
        assertEquals("", Logs.limpio(null));
    }
}
