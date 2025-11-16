package com.synopsis.product.entity.dto;

import lombok.Data;

@Data
public class ProductRequest {

    private String nombre;
    private String descripcion;
    private Double precio;
    private Integer stock;
    private Boolean activo;
}