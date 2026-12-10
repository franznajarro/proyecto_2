package pe.proyecto_2.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.proyecto_2.dao.UsuarioDao;
import pe.proyecto_2.model.Usuario;

/** Pruebas de seguridad de la gestión de usuarios: política de contraseñas, roles y autoprotección. */
class UsuarioServiceSeguridadTest {

    private UsuarioDao dao;
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        dao = mock(UsuarioDao.class);
        service = new UsuarioService(dao, new BCryptPasswordEncoder());
        when(dao.buscarPorCorreo(any())).thenReturn(Optional.empty());
    }

    @Test
    void exigeLetrasYNumerosEnLaContrasena() {
        assertThrows(IllegalArgumentException.class, () -> service.crear("Ana", "ana@x.pe", "soloLetrasAqui", "VENDEDOR"));
        assertThrows(IllegalArgumentException.class, () -> service.crear("Ana", "ana@x.pe", "12345678", "VENDEDOR"));
        verify(dao, never()).guardar(any());
    }

    @Test
    void noPermiteRolesInventados() {
        assertThrows(IllegalArgumentException.class, () -> service.crear("Ana", "ana@x.pe", "Clave1234", "SUPERADMIN"));
    }

    @Test
    void cadaHashBCryptEsDistintoAunConLaMismaClave() {
        BCryptPasswordEncoder enc = new BCryptPasswordEncoder();
        assertNotEquals(enc.encode("Clave1234"), enc.encode("Clave1234"));
    }

    @Test
    void elAdministradorNoPuedeDesactivarSuPropiaCuenta() {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setCorreo("admin@sportzone.pe");
        when(dao.buscarPorId(1L)).thenReturn(Optional.of(u));
        assertThrows(IllegalArgumentException.class, () -> service.cambiarEstado(1L, false, "ADMIN@sportzone.pe"));
        verify(dao, never()).cambiarEstado(anyLong(), anyBoolean());
    }

    @Test
    void sePuedeDesactivarOtroUsuario() {
        Usuario u = new Usuario();
        u.setId(2L);
        u.setCorreo("vendedor@sportzone.pe");
        when(dao.buscarPorId(2L)).thenReturn(Optional.of(u));
        service.cambiarEstado(2L, false, "admin@sportzone.pe");
        verify(dao).cambiarEstado(2L, false);
    }

    @Test
    void actualizarUsuarioInexistenteFalla() {
        when(dao.buscarPorId(50L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.actualizar(50L, "Ana", "VENDEDOR"));
    }
}
