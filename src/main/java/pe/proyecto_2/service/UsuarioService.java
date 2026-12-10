package pe.proyecto_2.service;

import com.google.common.base.Preconditions;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pe.proyecto_2.dao.UsuarioDao;
import pe.proyecto_2.model.Usuario;
import pe.proyecto_2.util.Logs;

/** Reglas de negocio de usuarios y roles (RF-02, RF-03). Una sola responsabilidad (SOLID - S). */
@Service
public class UsuarioService {

    private static final Logger audit = LoggerFactory.getLogger("auditoria");
    private static final String REGEX_CORREO = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";

    private final UsuarioDao usuarioDao;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioDao usuarioDao, PasswordEncoder passwordEncoder) {
        this.usuarioDao = usuarioDao;
        this.passwordEncoder = passwordEncoder;
    }

    public void crear(String nombre, String correo, String passwordPlano, String rol) {
        validarNombreYRol(nombre, rol);
        Preconditions.checkArgument(StringUtils.isNotBlank(correo)
                && StringUtils.trim(correo).matches(REGEX_CORREO), "El correo no es válido");
        Preconditions.checkArgument(passwordPlano != null && passwordPlano.length() >= 8
                && passwordPlano.matches(".*[A-Za-z].*") && passwordPlano.matches(".*\\d.*"),
                "La contraseña debe tener al menos 8 caracteres, con letras y números");

        String correoNormalizado = StringUtils.lowerCase(StringUtils.trim(correo));
        Preconditions.checkArgument(usuarioDao.buscarPorCorreo(correoNormalizado).isEmpty(),
                "Ya existe un usuario con ese correo");

        Usuario u = new Usuario();
        u.setNombre(StringUtils.trim(nombre));
        u.setCorreo(correoNormalizado);
        u.setPassword(passwordEncoder.encode(passwordPlano)); // hash BCrypt, nunca texto plano
        u.setRolNombre(rol);
        u.setEstado(true);
        usuarioDao.guardar(u);
        audit.info("Usuario creado: correo={} rol={}", Logs.limpio(correoNormalizado), rol); // sin contraseña en logs
    }

    public void actualizar(Long id, String nombre, String rol) {
        validarNombreYRol(nombre, rol);
        Preconditions.checkArgument(usuarioDao.buscarPorId(id).isPresent(), "El usuario no existe");
        usuarioDao.actualizar(id, StringUtils.trim(nombre), rol);
        audit.info("Usuario actualizado: id={} rol={}", id, rol);
    }

    public void cambiarEstado(Long id, boolean activo, String correoActual) {
        Usuario u = usuarioDao.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("El usuario no existe"));
        Preconditions.checkArgument(activo || !u.getCorreo().equalsIgnoreCase(correoActual),
                "No puede desactivar su propia cuenta");
        usuarioDao.cambiarEstado(id, activo);
        audit.info("Usuario {}: correo={}", activo ? "activado" : "desactivado", Logs.limpio(u.getCorreo()));
    }

    public java.util.Optional<Usuario> buscar(Long id) {
        return usuarioDao.buscarPorId(id);
    }

    public List<Usuario> listar() {
        return usuarioDao.listar();
    }

    private void validarNombreYRol(String nombre, String rol) {
        Preconditions.checkArgument(StringUtils.isNotBlank(nombre), "El nombre es obligatorio");
        Preconditions.checkArgument("ADMIN".equals(rol) || "VENDEDOR".equals(rol), "Rol no permitido");
    }
}
