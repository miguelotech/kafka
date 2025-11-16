package com.synopsis.product.consumer;

import com.synopsis.product.entity.dto.ProductRequest;
import com.synopsis.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductConsumerService {

    private final ProductService productService;

    @KafkaListener(topics = "product-create-topic", groupId = "product-group")
    public void consume(ProductRequest productRequest) {
        productService.persist(productRequest)
                .doOnSuccess(saved -> log.info("Producto persistido: {}", saved.getNombre()))
                .doOnError(error -> log.error("Error persistiendo producto", error))
                .subscribe();
    }
}
