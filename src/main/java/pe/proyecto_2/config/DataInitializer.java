package pe.proyecto_2.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import pe.proyecto_2.dao.UsuarioDao;
import pe.proyecto_2.service.UsuarioService;

/** Crea el administrador inicial (con hash BCrypt) si no existe. */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioDao usuarioDao;
    private final UsuarioService usuarioService;
    private final String adminCorreo;
    private final String adminPassword;

    public DataInitializer(UsuarioDao usuarioDao, UsuarioService usuarioService,
                           @Value("${sportzone.admin.correo}") String adminCorreo,
                           @Value("${sportzone.admin.password}") String adminPassword) {
        this.usuarioDao = usuarioDao;
        this.usuarioService = usuarioService;
        this.adminCorreo = adminCorreo;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (usuarioDao.buscarPorCorreo(adminCorreo).isEmpty()) {
            usuarioService.crear("Administrador SportZone", adminCorreo, adminPassword, "ADMIN");
            log.info("Administrador inicial creado: {}", adminCorreo);
        }
    }
}
