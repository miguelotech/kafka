package com.synopsis.product.controller;

import com.synopsis.product.entity.dto.ProductRequest;
import com.synopsis.product.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService service;

    @PostMapping
    public Mono<ResponseEntity<Void>> create(@Valid @RequestBody ProductRequest request) {
        return service.publishCreateEvent(request)
                .thenReturn(ResponseEntity.accepted().build());
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<Void>> delete(@PathVariable Long id) {
        return service.delete(id)
                .then(Mono.just(ResponseEntity.noContent().build()));
    }
}
