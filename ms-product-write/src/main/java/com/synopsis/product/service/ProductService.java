package com.synopsis.product.service;

import com.synopsis.product.entity.Product;
import com.synopsis.product.entity.dto.ProductRequest;
import com.synopsis.product.entity.dto.ProductResponse;
import com.synopsis.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final KafkaTemplate<String, ProductRequest> kafkaTemplate;
    private final ProductRepository repository;

    private static final String PRODUCT_CREATE_TOPIC = "product-create-topic";

    public Mono<Void> publishCreateEvent(ProductRequest request) {
        return Mono.fromCompletionStage(kafkaTemplate.send(PRODUCT_CREATE_TOPIC, request))
                .then();
    }

    public Mono<ProductResponse> persist(ProductRequest request) {
        Product product = toEntity(request);
        product.setFechaCreacion(LocalDateTime.now());
        return repository.save(product).map(ProductResponse::new);
    }

    public Mono<Void> delete(Long id) {
        return repository.deleteById(id);
    }

    private Product toEntity(ProductRequest request) {
        return Product.builder()
                .nombre(request.getNombre())
                .descripcion(request.getDescripcion())
                .precio(request.getPrecio())
                .stock(request.getStock())
                .activo(request.getActivo())
                .build();
    }
}
