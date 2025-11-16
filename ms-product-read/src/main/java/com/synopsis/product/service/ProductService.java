package com.synopsis.product.service;

import com.synopsis.product.entity.Product;
import com.synopsis.product.entity.dto.ProductResponse;
import com.synopsis.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.*;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository repository;

    public Mono<ProductResponse> findById(Long id) {
        return repository.findById(id).map(product -> new ProductResponse(
                product.getId(),
                product.getNombre(),
                product.getDescripcion(),
                product.getPrecio(),
                product.getStock(),
                product.getActivo(),
                product.getFechaCreacion()));
    }

    public Flux<ProductResponse> findAll() {
        return repository.findAll().map(product -> new ProductResponse(
                product.getId(),
                product.getNombre(),
                product.getDescripcion(),
                product.getPrecio(),
                product.getStock(),
                product.getActivo(),
                product.getFechaCreacion()));
    }
}
