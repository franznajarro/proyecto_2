package pe.proyecto_2.service;

import com.google.common.base.Preconditions;
import java.util.List;
import java.util.Optional;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.proyecto_2.dao.ClienteDao;
import pe.proyecto_2.model.Cliente;

/** RF-07: registrar y consultar clientes. */
@Service
public class ClienteService {

    private static final Logger log = LoggerFactory.getLogger(ClienteService.class);
    private static final String REGEX_CORREO = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";

    private final ClienteDao dao;

    public ClienteService(ClienteDao dao) { this.dao = dao; }

    public List<Cliente> listar(String filtro) { return dao.listar(filtro); }
    public Optional<Cliente> buscar(Long id) { return dao.buscarPorId(id); }

    public void guardar(Cliente c) {
        String doc = StringUtils.trim(c.getDocumento());
        String nombres = StringUtils.trim(c.getNombres());
        String tel = StringUtils.trimToNull(c.getTelefono());
        String correo = StringUtils.lowerCase(StringUtils.trimToNull(c.getCorreo()));

        Preconditions.checkArgument(doc != null && doc.matches("\\d{8}|\\d{11}"),
                "El documento debe ser un DNI (8 dígitos) o RUC (11 dígitos)");
        Preconditions.checkArgument(StringUtils.isNotBlank(nombres) && nombres.length() <= 120,
                "El nombre del cliente es obligatorio");
        Preconditions.checkArgument(tel == null || tel.matches("\\d{6,15}"), "El teléfono solo admite números");
        Preconditions.checkArgument(correo == null || correo.matches(REGEX_CORREO), "El correo no es válido");
        Preconditions.checkArgument(
            dao.buscarPorDocumento(doc).filter(x -> !x.getId().equals(c.getId())).isEmpty(),
            "Ya existe un cliente con ese documento");

        c.setDocumento(doc);
        c.setNombres(nombres);
        c.setTelefono(tel);
        c.setCorreo(correo);
        if (c.getId() == null) {
            dao.insertar(c);
            log.info("Cliente registrado: {}", doc);
        } else {
            Preconditions.checkArgument(dao.buscarPorId(c.getId()).isPresent(), "El cliente no existe");
            dao.actualizar(c);
            log.info("Cliente actualizado: {}", doc);
        }
    }
}
