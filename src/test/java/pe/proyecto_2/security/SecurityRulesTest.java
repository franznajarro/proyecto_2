package pe.proyecto_2.security;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pe.proyecto_2.controller.ProductoController;
import pe.proyecto_2.service.CategoriaService;
import pe.proyecto_2.service.ProductoService;

/**
 * Pruebas de seguridad (autorización, CSRF, cabeceras y Actuator) contra la configuración real de SecurityConfig.
 * No necesitan base de datos: los servicios están simulados.
 */
@WebMvcTest(ProductoController.class)
@Import(SecurityConfig.class)
class SecurityRulesTest {

    @Autowired MockMvc mvc;
    @MockBean ProductoService productoService;
    @MockBean CategoriaService categoriaService;

    private static RequestPostProcessor desde(String ip) {
        return request -> { request.setRemoteAddr(ip); return request; };
    }

    @Test
    void sinSesionSeRedirigeAlLogin() throws Exception {
        mvc.perform(get("/productos"))
           .andExpect(status().is3xxRedirection())
           .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(roles = "VENDEDOR")
    void vendedorNoAccedeAZonasDeAdministrador() throws Exception {
        List<String> rutas = List.of("/usuarios", "/categorias", "/reportes", "/reportes/inventario.xlsx",
                                     "/productos/nuevo", "/productos/5/editar");
        for (String ruta : rutas) {
            mvc.perform(get(ruta)).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithMockUser(roles = "VENDEDOR")
    void vendedorNoPuedeModificarProductos() throws Exception {
        mvc.perform(post("/productos/guardar").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/productos/5/estado").with(csrf()).param("activo", "false"))
           .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administradorSiPuedeCambiarElEstadoDeUnProducto() throws Exception {
        mvc.perform(post("/productos/5/estado").with(csrf()).param("activo", "false"))
           .andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unPostSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/productos/5/estado").param("activo", "false"))
           .andExpect(status().isForbidden());
    }

    @Test
    void lasRespuestasIncluyenCabecerasDeSeguridad() throws Exception {
        mvc.perform(get("/productos"))
           .andExpect(header().exists("Content-Security-Policy"))
           .andExpect(header().string("X-Frame-Options", "DENY"))
           .andExpect(header().string("X-Content-Type-Options", "nosniff"))
           .andExpect(header().string("Referrer-Policy", "same-origin"));
    }

    @Test
    @WithMockUser(roles = "VENDEDOR")
    void actuatorEstaBloqueadoParaUnVendedorDesdeInternet() throws Exception {
        mvc.perform(get("/actuator/prometheus").with(desde("203.0.113.9")))
           .andExpect(status().isForbidden());
    }

    @Test
    void actuatorSinSesionDesdeInternetPideLogin() throws Exception {
        mvc.perform(get("/actuator/prometheus").with(desde("203.0.113.9")))
           .andExpect(status().is3xxRedirection());
    }

    @Test
    void actuatorPermiteAccesoDesdeLaRedLocal() throws Exception {
        for (String ip : List.of("127.0.0.1", "172.18.0.5")) {
            mvc.perform(get("/actuator/prometheus").with(desde(ip)))
               .andExpect(r -> {
                   assertNotEquals(403, r.getResponse().getStatus());
                   assertNotEquals(302, r.getResponse().getStatus());
               });
        }
    }

    @Test
    void elEstadoDeSaludEsPublico() throws Exception {
        mvc.perform(get("/actuator/health").with(desde("203.0.113.9")))
           .andExpect(r -> {
               assertNotEquals(403, r.getResponse().getStatus());
               assertNotEquals(302, r.getResponse().getStatus());
           });
    }
}
