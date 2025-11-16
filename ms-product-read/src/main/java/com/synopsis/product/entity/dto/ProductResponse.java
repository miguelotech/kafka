package com.synopsis.product.entity.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ProductResponse {

    private Long id;
    private String nombre;
    private String descripcion;
    private Double precio;
    private Integer stock;
    private Boolean activo;
    private LocalDateTime fechaCreacion;

    // Constructor con todos los parámetros
    public ProductResponse(Long id, String nombre, String descripcion, Double precio, Integer stock, Boolean activo, LocalDateTime fechaCreacion) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.precio = precio;
        this.stock = stock;
        this.activo = activo;
        this.fechaCreacion = fechaCreacion;
    }
}
