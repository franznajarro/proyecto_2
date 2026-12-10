package pe.proyecto_2.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import pe.proyecto_2.dao.UsuarioDao;
import pe.proyecto_2.model.Usuario;
import pe.proyecto_2.util.Logs;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(CustomUserDetailsService.class);
    private final UsuarioDao usuarioDao;
    private final LoginAttemptService intentos;

    public CustomUserDetailsService(UsuarioDao usuarioDao, LoginAttemptService intentos) {
        this.usuarioDao = usuarioDao;
        this.intentos = intentos;
    }

    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        String normalizado = correo.trim().toLowerCase();
        Usuario u = usuarioDao.buscarPorCorreo(normalizado)
            .orElseThrow(() -> {
                log.warn("Intento de login con correo inexistente: {}", Logs.limpio(correo));
                return new UsernameNotFoundException("Credenciales inválidas");
            });
        return User.withUsername(u.getCorreo())
            .password(u.getPassword())
            .roles(u.getRolNombre())          // ROLE_ADMIN / ROLE_VENDEDOR
            .disabled(!Boolean.TRUE.equals(u.getEstado()))
            .accountLocked(intentos.bloqueado(normalizado))
            .build();
    }
}
