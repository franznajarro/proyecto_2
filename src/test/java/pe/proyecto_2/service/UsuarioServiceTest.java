package pe.proyecto_2.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import pe.proyecto_2.dao.UsuarioDao;
import pe.proyecto_2.model.Usuario;

class UsuarioServiceTest {

    private UsuarioDao dao;
    private UsuarioService service;

    @BeforeEach
    void setUp() {
        dao = mock(UsuarioDao.class);
        service = new UsuarioService(dao, new BCryptPasswordEncoder());
    }

    @Test
    void rechazaContrasenaCorta() {
        assertThrows(IllegalArgumentException.class,
            () -> service.crear("Ana", "ana@sportzone.pe", "123", "VENDEDOR"));
        verify(dao, never()).guardar(any());
    }

    @Test
    void rechazaCorreoInvalido() {
        assertThrows(IllegalArgumentException.class,
            () -> service.crear("Ana", "correo-malo", "Clave1234", "VENDEDOR"));
    }

    @Test
    void rechazaCorreoDuplicado() {
        when(dao.buscarPorCorreo("ana@sportzone.pe")).thenReturn(Optional.of(new Usuario()));
        assertThrows(IllegalArgumentException.class,
            () -> service.crear("Ana", "ana@sportzone.pe", "Clave1234", "VENDEDOR"));
    }

    @Test
    void guardaUsuarioConPasswordHasheada() {
        when(dao.buscarPorCorreo("ana@sportzone.pe")).thenReturn(Optional.empty());
        service.crear("Ana", "Ana@SportZone.pe", "Clave1234", "VENDEDOR");
        verify(dao).guardar(argThat(u ->
            u.getCorreo().equals("ana@sportzone.pe")
            && !u.getPassword().equals("Clave1234")
            && u.getPassword().startsWith("$2")));
    }
}
