package pe.proyecto_2.security;

import com.google.common.base.Ticker;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Defensa contra fuerza bruta: tras N fallos seguidos la cuenta queda bloqueada unos minutos.
 * Los contadores viven en memoria (Guava Cache) y caducan solos; el bloqueo se levanta con un login correcto
 * o al vencer el tiempo.
 */
@Service
public class LoginAttemptService {

    private final int maxIntentos;
    private final Cache<String, Integer> fallos;

    @Autowired
    public LoginAttemptService(@Value("${sportzone.seguridad.max-intentos:5}") int maxIntentos,
                               @Value("${sportzone.seguridad.minutos-bloqueo:15}") int minutosBloqueo) {
        this(maxIntentos, minutosBloqueo, Ticker.systemTicker());
    }

    LoginAttemptService(int maxIntentos, int minutosBloqueo, Ticker ticker) {
        this.maxIntentos = maxIntentos;
        this.fallos = CacheBuilder.newBuilder()
            .expireAfterWrite(minutosBloqueo, TimeUnit.MINUTES)
            .ticker(ticker)
            .build();
    }

    public void fallo(String usuario) {
        fallos.asMap().merge(clave(usuario), 1, Integer::sum);
    }

    public void exito(String usuario) {
        fallos.invalidate(clave(usuario));
    }

    public boolean bloqueado(String usuario) {
        Integer n = fallos.getIfPresent(clave(usuario));
        return n != null && n >= maxIntentos;
    }

    private static String clave(String usuario) {
        return StringUtils.lowerCase(StringUtils.trimToEmpty(usuario));
    }
}
