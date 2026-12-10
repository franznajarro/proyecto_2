package pe.proyecto_2.model;

/** Entidad Usuario (capa model). Atributos privados y acceso controlado (encapsulamiento). */
public class Usuario {
    private Long id;
    private String rolNombre;
    private String nombre;
    private String correo;
    private String password;
    private Boolean estado;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRolNombre() { return rolNombre; }
    public void setRolNombre(String rolNombre) { this.rolNombre = rolNombre; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public Boolean getEstado() { return estado; }
    public void setEstado(Boolean estado) { this.estado = estado; }
}
