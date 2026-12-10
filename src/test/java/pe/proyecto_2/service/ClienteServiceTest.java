package pe.proyecto_2.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.proyecto_2.dao.ClienteDao;
import pe.proyecto_2.model.Cliente;

class ClienteServiceTest {

    private ClienteDao dao;
    private ClienteService service;

    @BeforeEach
    void setUp() {
        dao = mock(ClienteDao.class);
        service = new ClienteService(dao);
        when(dao.buscarPorDocumento(any())).thenReturn(Optional.empty());
    }

    private Cliente cliente(String doc) {
        Cliente c = new Cliente();
        c.setDocumento(doc);
        c.setNombres("  Ana Torres  ");
        c.setCorreo("ANA@Correo.com");
        return c;
    }

    @Test
    void guardaClienteNormalizandoDatos() {
        Cliente c = cliente("12345678");
        service.guardar(c);
        assertEquals("Ana Torres", c.getNombres());
        assertEquals("ana@correo.com", c.getCorreo());
        verify(dao).insertar(c);
    }

    @Test
    void aceptaRucDeOnceDigitos() {
        service.guardar(cliente("20123456789"));
        verify(dao).insertar(any());
    }

    @Test
    void rechazaDocumentoConFormatoInvalido() {
        assertThrows(IllegalArgumentException.class, () -> service.guardar(cliente("123")));
        assertThrows(IllegalArgumentException.class, () -> service.guardar(cliente("ABCDEFGH")));
        verify(dao, never()).insertar(any());
    }

    @Test
    void rechazaDocumentoDuplicado() {
        Cliente existente = new Cliente();
        existente.setId(7L);
        when(dao.buscarPorDocumento("12345678")).thenReturn(Optional.of(existente));
        assertThrows(IllegalArgumentException.class, () -> service.guardar(cliente("12345678")));
    }

    @Test
    void rechazaTelefonoYCorreoInvalidos() {
        Cliente c = cliente("12345678");
        c.setTelefono("abc");
        assertThrows(IllegalArgumentException.class, () -> service.guardar(c));
        Cliente d = cliente("12345678");
        d.setCorreo("sin-arroba");
        assertThrows(IllegalArgumentException.class, () -> service.guardar(d));
    }

    @Test
    void actualizaClienteExistente() {
        Cliente c = cliente("12345678");
        c.setId(3L);
        when(dao.buscarPorId(3L)).thenReturn(Optional.of(c));
        service.guardar(c);
        verify(dao).actualizar(c);
        verify(dao, never()).insertar(any());
    }
}
