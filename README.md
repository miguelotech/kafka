# Microservicios de productos sobre Kafka

## 1. Visión general
Este repositorio contiene dos microservicios Spring Boot 3.5 (Java 21) que comparten la misma base de datos reactiva y se comunican de manera asíncrona a través de Kafka:

- **ms-product-write**: recibe solicitudes REST para crear y eliminar productos. Los `POST` no escriben directamente en la base de datos; en su lugar publican un mensaje en Kafka y devuelven `202 Accepted`. Un consumidor interno procesa el tópico y persiste el producto de forma reactiva.
- **ms-product-read**: expone endpoints de solo lectura alimentados por R2DBC/PostgreSQL para obtener todos los productos o uno en particular.

Ambos proyectos usan Spring WebFlux, Spring Data R2DBC, Lombok y MapStruct (listo para futuros mapeos). El esquema relacional compartido está en `src/main/resources/schema.sql`.

## 2. Arquitectura lógica

```
Cliente HTTP
    │ POST /api/products
    ▼
ms-product-write ──KafkaTemplate──▶ Kafka topic product-create-topic ──▶ ProductConsumerService ──▶ PostgreSQL
    ▲                                                                                                 │
    │ DELETE /api/products/{id} (delete directo via R2DBC)                                            │
    └─────────────────────────────────────────────────────────────────────────────────────────────────┘
Cliente HTTP ──GET /api/products[/ {id}]──▶ ms-product-read ──Flux/Mono──▶ PostgreSQL (replicando lectura reactiva)
```

### Componentes
- **ms-product-write** (`./ms-product-write`): controlador WebFlux, servicio que publica eventos con `KafkaTemplate`, consumidor `@KafkaListener`, repositorio R2DBC y configuración Kafka JSON (serializa `ProductRequest`).
- **ms-product-read** (`./ms-product-read`): controlador WebFlux + servicio que consulta la misma tabla `products`.
- **PostgreSQL**: almacena la entidad `products (id, nombre, descripcion, precio, stock, activo, fecha_creacion)`.
- **Kafka + Zookeeper**: cola de eventos `product-create-topic` (por defecto no se crea automáticamente; conviene crearlo explícitamente).
- **docker-compose**: orquesta toda la infraestructura (incluye healthcheck para PostgreSQL y mapeos de puertos).

## 3. Estructura relevante del repositorio

```
.
├── docker-compose.yml
├── postman-products.collection.json
├── ms-product-write/
│   ├── Dockerfile
│   ├── build.gradle
│   └── src/main/java/com/synopsis/product
│       ├── config/KafkaConfig.java
│       ├── consumer/ProductConsumerService.java
│       ├── controller/ProductController.java
│       ├── entity/{Product, dto/*}
│       ├── repository/ProductRepository.java
│       └── service/ProductService.java
└── ms-product-read/
    ├── Dockerfile
    ├── build.gradle
    └── src/main/java/com/synopsis/product
        ├── controller/ProductController.java
        ├── entity/{Product, dto/ProductResponse.java}
        ├── repository/ProductRepository.java
        └── service/ProductService.java
```

## 4. Flujo de eventos
1. El cliente manda `POST /api/products` con un `ProductRequest`.
2. `ms-product-write` valida el payload, publica el mensaje en `product-create-topic` y responde inmediatamente con `202 Accepted`.
3. `ProductConsumerService` escucha el tópico, construye la entidad `Product`, asigna `fechaCreacion` y guarda usando R2DBC. Los errores quedan en los logs.
4. `ms-product-read` expone `GET /api/products` (lista reactiva) y `GET /api/products/{id}` (Mono) leyendo de PostgreSQL.
5. `DELETE /api/products/{id}` en `ms-product-write` elimina directamente desde el repositorio reactivo.

## 5. Requisitos previos
- JDK 21 + Gradle Wrapper (no es necesario tener Gradle instalado).
- Docker 24+ y Docker Compose v2.
- Acceso a los puertos locales 5432, 2181, 9092/19092, 8081 y 8082.
- (Opcional) Postman o cURL para pruebas.

## 6. Configuración clave de entorno

| Variable | Valor local (fuera de Docker) | Valor dentro de la red de Docker |
|----------|-------------------------------|----------------------------------|
| `SPRING_R2DBC_URL` | `r2dbc:postgresql://localhost:5432/products_db` | `r2dbc:postgresql://postgres:5432/products_db` |
| `SPRING_R2DBC_USERNAME` | `postgres` | `postgres` |
| `SPRING_R2DBC_PASSWORD` | `postgres` | `postgres` |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `localhost:19092` | `kafka:9092` |
| `PRODUCT_TOPIC` | `product-create-topic` | `product-create-topic` |

## 7. Puesta en marcha completa con Docker Compose

1. **Compilar e imagen Docker** (una vez por cambio de código):
   ```bash
   docker build -t ms-product-write:1.0 ./ms-product-write
   docker build -t ms-product-read:1.0 ./ms-product-read
   ```
2. **Levantar toda la pila** (desde la raíz del repo):
   ```bash
   docker compose up -d
   ```
3. **Crear el tópico en Kafka** (solo si el broker no lo crea automáticamente):
   ```bash
   docker exec -it products-kafka \
     kafka-topics --create --if-not-exists \
       --topic product-create-topic \
       --bootstrap-server localhost:9092 \
       --partitions 1 --replication-factor 1
   ```
4. **Ver logs en vivo**:
   ```bash
   docker compose logs -f ms-product-write ms-product-read
   ```
5. **Detener**:
   ```bash
   docker compose down
   # docker compose down -v  # elimina volúmenes (incluye datos de PostgreSQL)
   ```

> Nota: el Dockerfile de `ms-product-read` expone el puerto 8081 aunque el servicio escucha en 8082. El `docker-compose.yml` ya publica `8082:8082`, pero si reutilizas la imagen fuera de Compose conviene ajustar el `EXPOSE`.

## 8. Arranque local (sin contenedores para los microservicios)

1. **Infraestructura base**:
   ```bash
   docker compose up -d postgres zookeeper kafka
   ```
2. **ms-product-write**:
   ```powershell
   cd ms-product-write
   $env:SPRING_R2DBC_URL="r2dbc:postgresql://localhost:5432/products_db"
   $env:SPRING_R2DBC_USERNAME="postgres"
   $env:SPRING_R2DBC_PASSWORD="postgres"
   $env:SPRING_KAFKA_BOOTSTRAP_SERVERS="localhost:19092"
   ./gradlew bootRun
   ```
   ```bash
   # macOS/Linux
   cd ms-product-write
   export SPRING_R2DBC_URL="r2dbc:postgresql://localhost:5432/products_db"
   export SPRING_R2DBC_USERNAME="postgres"
   export SPRING_R2DBC_PASSWORD="postgres"
   export SPRING_KAFKA_BOOTSTRAP_SERVERS="localhost:19092"
   ./gradlew bootRun
   ```
3. **ms-product-read** (en otra terminal):
   ```powershell
   cd ms-product-read
   $env:SPRING_R2DBC_URL="r2dbc:postgresql://localhost:5432/products_db"
   $env:SPRING_R2DBC_USERNAME="postgres"
   $env:SPRING_R2DBC_PASSWORD="postgres"
   ./gradlew bootRun
   ```
   (Las exportaciones son equivalentes en bash.)

## 9. Pruebas manuales

- **Crear producto** (POST → 202):
  ```bash
  curl -i -X POST http://localhost:8081/api/products \
    -H "Content-Type: application/json" \
    -d '{"nombre":"Teclado","descripcion":"RGB","precio":120.5,"stock":10,"activo":true}'
  ```
- **Consultar todos**:
  ```bash
  curl http://localhost:8082/api/products
  ```
- **Consultar por id**:
  ```bash
  curl http://localhost:8082/api/products/1
  ```
- **Eliminar**:
  ```bash
  curl -i -X DELETE http://localhost:8081/api/products/1
  ```

Recuerda que, tras el `POST`, puede haber unos segundos hasta que el consumidor persista el registro. Verifica los logs de `ms-product-write` si deseas confirmar la ingestión.

## 10. Colección Postman
Importa `postman-products.collection.json` desde la raíz del repositorio para obtener las peticiones preconfiguradas (perfiles local y Docker).

## 11. Resolución de problemas
- **Kafka no recibe mensajes**: confirma que `SPRING_KAFKA_BOOTSTRAP_SERVERS` apunta al puerto correcto (`kafka:9092` dentro de Docker o `localhost:19092` desde el host) y que el tópico existe (`docker exec -it products-kafka kafka-topics --describe --topic product-create-topic --bootstrap-server localhost:9092`).
- **Errores de conexión a PostgreSQL**: espera a que el healthcheck marque `healthy` o revisa `docker compose ps`. Si corres los servicios fuera de Docker, asegúrate de que el puerto 5432 no esté ocupado.
- **Mapeos de puertos**: `ms-product-write` queda en `http://localhost:8081`, `ms-product-read` en `http://localhost:8082`, PostgreSQL en `localhost:5432`, Kafka accesible vía `localhost:19092`.
- **MapStruct/Lombok**: si tu IDE no reconoce las anotaciones, habilita “annotation processing”.

## 12. Extensiones posibles
- Agregar tests reactivos para el flujo Kafka → R2DBC usando `spring-kafka-test`.
- Externalizar las credenciales mediante Spring Cloud Config (ya se incluye la dependencia en `ms-product-read`; basta conectar un servidor de configuración).

