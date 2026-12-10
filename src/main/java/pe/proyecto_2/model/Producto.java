package pe.proyecto_2.model;

import java.math.BigDecimal;

public class Producto {
    private Long id;
    private Long categoriaId;
    private String categoriaNombre;
    private String codigo;
    private String nombre;
    private BigDecimal precio;
    private Integer stock;
    private Integer stockMinimo;
    private Boolean estado;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Long categoriaId) { this.categoriaId = categoriaId; }
    public String getCategoriaNombre() { return categoriaNombre; }
    public void setCategoriaNombre(String categoriaNombre) { this.categoriaNombre = categoriaNombre; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public Integer getStock() { return stock; }
    public void setStock(Integer stock) { this.stock = stock; }
    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }
    public Boolean getEstado() { return estado; }
    public void setEstado(Boolean estado) { this.estado = estado; }

    /** Regla de negocio RF-06: AGOTADO, BAJO (stock <= mínimo) o SUFICIENTE. */
    public String getEstadoStock() {
        if (stock == null || stock <= 0) return "AGOTADO";
        if (stockMinimo != null && stock <= stockMinimo) return "BAJO";
        return "SUFICIENTE";
    }

    /** Nivel 0-100 para el medidor visual: 100% = tres veces el stock mínimo. */
    public int getNivelStock() {
        if (stock == null || stock <= 0) return 0;
        int base = Math.max(stockMinimo == null ? 1 : stockMinimo, 1) * 3;
        return Math.max(6, Math.min(100, stock * 100 / base));
    }
}
