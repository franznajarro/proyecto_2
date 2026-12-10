package pe.proyecto_2.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.expression.WebExpressionAuthorizationManager;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

@Configuration
public class SecurityConfig {

    /** Actuator: solo administradores o llamadas desde la propia máquina / red privada (Prometheus en Docker). */
    private static final String ACTUATOR_ACCESO =
        "hasRole('ADMIN') or hasIpAddress('127.0.0.1') or hasIpAddress('::1') or hasIpAddress('0:0:0:0:0:0:0:1') "
      + "or hasIpAddress('10.0.0.0/8') or hasIpAddress('172.16.0.0/12') or hasIpAddress('192.168.0.0/16')";

    private static final String CSP =
        "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
      + "font-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(a -> a
                .requestMatchers("/login", "/css/**", "/js/**", "/favicon.svg").permitAll()
                .requestMatchers("/actuator/health/**").permitAll()
                .requestMatchers("/actuator/**").access(new WebExpressionAuthorizationManager(ACTUATOR_ACCESO))
                // Autorización por rol (RF-03)
                .requestMatchers("/usuarios/**", "/categorias/**", "/reportes/**").hasRole("ADMIN")
                .requestMatchers("/productos/nuevo", "/productos/guardar",
                                 "/productos/*/editar", "/productos/*/estado").hasRole("ADMIN")
                .anyRequest().authenticated())
            .formLogin(f -> f
                .loginPage("/login")
                .defaultSuccessUrl("/dashboard", true)
                .permitAll())
            .logout(l -> l
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll())
            // Cabeceras de seguridad (mitigan XSS, clickjacking y filtración de datos)
            .headers(h -> h
                .contentSecurityPolicy(c -> c.policyDirectives(CSP))
                .referrerPolicy(r -> r.policy(ReferrerPolicy.SAME_ORIGIN))
                .permissionsPolicy(p -> p.policy("geolocation=(), camera=(), microphone=()")))
            .addFilterAfter(new RequestLogFilter(), AnonymousAuthenticationFilter.class);
        // CSRF permanece activo (por defecto) y Thymeleaf agrega el token a cada formulario
        return http.build();
    }
}
