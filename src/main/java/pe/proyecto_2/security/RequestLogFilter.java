package pe.proyecto_2.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import pe.proyecto_2.util.Logs;

/**
 * Registra cada petición con un identificador único (requestId) y el usuario, para poder seguir una operación
 * completa en los logs. Se agrega a la cadena de seguridad después de autenticar.
 * No registra la cadena de consulta ni el cuerpo (podrían contener datos sensibles).
 */
public class RequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("acceso");
    private static final long UMBRAL_LENTO_MS = 1000;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String p = request.getRequestURI();
        return p.startsWith("/css/") || p.startsWith("/js/") || p.equals("/favicon.svg") || p.startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String id = UUID.randomUUID().toString().substring(0, 8);
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        MDC.put("requestId", id);
        MDC.put("usuario", a != null ? a.getName() : "anonimo");
        res.setHeader("X-Request-Id", id);
        long inicio = System.nanoTime();
        try {
            chain.doFilter(req, res);
        } finally {
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            int estado = res.getStatus();
            String linea = req.getMethod() + " " + Logs.limpio(req.getRequestURI());
            if (estado >= 500) {
                log.error("{} -> {} ({} ms)", linea, estado, ms);
            } else if (ms > UMBRAL_LENTO_MS) {
                log.warn("Petición lenta: {} -> {} ({} ms)", linea, estado, ms);
            } else {
                log.info("{} -> {} ({} ms)", linea, estado, ms);
            }
            MDC.remove("requestId");
            MDC.remove("usuario");
        }
    }
}
