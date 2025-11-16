package com.synopsis.product.entity.dto;

import com.synopsis.product.entity.Product;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductResponse {

    private Long id;
    private String nombre;
    private String descripcion;
    private Double precio;
    private Integer stock;
    private Boolean activo;
    private LocalDateTime fechaCreacion;

    public ProductResponse(Product product) {
        this.id = product.getId();
        this.nombre = product.getNombre();
        this.descripcion = product.getDescripcion();
        this.precio = product.getPrecio();
        this.stock = product.getStock();
        this.activo = product.getActivo();
        this.fechaCreacion = product.getFechaCreacion();
    }
}
