package pe.proyecto_2.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationFailureLockedEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import pe.proyecto_2.config.Metricas;
import pe.proyecto_2.util.Logs;

/** RNF-06: trazabilidad de inicios de sesión (sin registrar contraseñas) y conteo de intentos. */
@Component
public class AuditoriaLoginListener {

    private static final Logger audit = LoggerFactory.getLogger("auditoria");

    private final LoginAttemptService intentos;
    private final Metricas metricas;

    public AuditoriaLoginListener(LoginAttemptService intentos, Metricas metricas) {
        this.intentos = intentos;
        this.metricas = metricas;
    }

    @EventListener
    public void exito(AuthenticationSuccessEvent e) {
        String usuario = e.getAuthentication().getName();
        intentos.exito(usuario);
        metricas.loginExitoso();
        audit.info("Login exitoso: usuario={}", Logs.limpio(usuario));
    }

    @EventListener
    public void credencialesInvalidas(AuthenticationFailureBadCredentialsEvent e) {
        String usuario = e.getAuthentication().getName();
        intentos.fallo(usuario);
        metricas.loginFallido();
        audit.warn("Login fallido: usuario={} bloqueado={}", Logs.limpio(usuario), intentos.bloqueado(usuario));
    }

    @EventListener
    public void cuentaBloqueada(AuthenticationFailureLockedEvent e) {
        audit.warn("Intento de login con cuenta bloqueada: usuario={}", Logs.limpio(e.getAuthentication().getName()));
    }
}
