# Order Service (Servicio de Órdenes) 📦✈️

Este microservicio se encarga de la creación, almacenamiento y procesamiento de las órdenes de compra. Su puerto de ejecución predeterminado es el `8081` y utiliza una base de datos relacional **PostgreSQL** para la persistencia de datos.

---

## 🔌 Comunicación Inter-servicio: WebClient con Spring WebFlux

Para crear una orden, el servicio necesita verificar y descontar stock del inventario. Esta comunicación con `inventory-service` (puerto `8082`) se realiza de forma sincrónica-reactiva utilizando **Spring WebFlux (WebClient)** y el patrón **Declarative HTTP Client (Spring 6 HTTP Interfaces)**.

### 🧩 Componentes Utilizados

#### 1. La Interfaz del Cliente: [InventoryClient.java](file:///D:/Proyectos/spring-boot-projects/microservice-ecommerce/order-service/src/main/java/com/ecommerce/order_service/service/client/InventoryClient.java)
En lugar de escribir lógica para construir peticiones HTTP de forma explícita, declaramos la firma del método de la API usando anotaciones nativas de Spring:

```java
package com.ecommerce.order_service.service.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.PutExchange;

public interface InventoryClient {
    @PutExchange("/api/v1/inventory/reduce/{sku}")
    String reduceStock(@PathVariable String sku, @RequestParam Integer quantity);
}
```

* **`@PutExchange`**: Define que este método realizará una petición HTTP **PUT** al endpoint indicado.
* **`@PathVariable` y `@RequestParam`**: Enlazan automáticamente los argumentos de Java con la ruta dinámica y los query parameters de la URL.

---

#### 2. Configuración del Cliente: [WebClientConfig.java](file:///D:/Proyectos/spring-boot-projects/microservice-ecommerce/order-service/src/main/java/com/ecommerce/order_service/config/WebClientConfig.java)
Este componente configura el `WebClient` base y genera dinámicamente un Proxy en tiempo de ejecución que implementa la interfaz `InventoryClient`:

```java
package com.ecommerce.order_service.config;

import com.ecommerce.order_service.service.client.InventoryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient webClient() {
        return WebClient.builder()
                .baseUrl("http://localhost:8082") // Base URL del Inventory Service
                .build();
    }

    @Bean
    public InventoryClient inventoryClient(WebClient webClient) {
        // Se crea el adaptador usando WebClient de WebFlux
        WebClientAdapter adapter = WebClientAdapter.create(webClient);
        
        // Se construye la fábrica de Proxies HTTP de Spring 6
        HttpServiceProxyFactory factory = HttpServiceProxyFactory.builderFor(adapter).build();
        
        // Se crea la implementación proxy del cliente
        return factory.createClient(InventoryClient.class);
    }
}
```

---

#### 3. Consumo en la Lógica de Negocio: [OrderServiceImpl.java](file:///D:/Proyectos/spring-boot-projects/microservice-ecommerce/order-service/src/main/java/com/ecommerce/order_service/service/impl/OrderServiceImpl.java)
El proxy de `InventoryClient` se inyecta mediante constructor (`@RequiredArgsConstructor` de Lombok) y se utiliza de manera limpia como si fuera una clase local de Java:

```java
@Service
@Slf4j
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final InventoryClient inventoryClient; // Inyección de la interfaz proxy

    @Override
    public OrderResponse placeOrder(OrderRequest orderRequest) {
        log.info("Colocando nuevo pedido");
        Order order = orderMapper.toOrder(orderRequest);

        // Se recorren los artículos del pedido para reducir el stock en el inventario
        for(var item : order.getItems()) {
            String sku = item.getSku();
            Integer quantity = item.getQuantity();
            
            // Llamada síncrona/bloqueante de red gestionada por WebClient
            inventoryClient.reduceStock(sku, quantity);
        }

        order.setNumberOrder(UUID.randomUUID().toString());
        OrderResponse orderResponse = orderMapper.toOrderResponse(orderRepository.save(order));
        return orderResponse;
    }
    
    // ... otros métodos
}
```

---

## ⚖️ Comparativa: HTTP Interfaces vs WebClient Tradicional

| Criterio | Clientes Declarativos (HTTP Interfaces) 🌟 | WebClient Tradicional (Manual) ⚠️ |
| :--- | :--- | :--- |
| **Legibilidad** | Excelente. Se comporta como una interfaz limpia de repositorio. | Verboso. Requiere encadenamiento de métodos como `.uri()`, `.retrieve()`, etc. |
| **Mantenibilidad** | Alta. Cambiar endpoints solo requiere actualizar anotaciones en la interfaz. | Media. El código de construcción HTTP está mezclado con la lógica de negocio. |
| **Pruebas Unitarias** | Muy fácil de simular (*mockear*) mediante JUnit/Mockito. | Complejo. Requiere simular constructores y flujos fluidos de WebClient. |

---

## ⚡ Relación entre WebClient y Virtual Threads (Java 21)

Por definición, `WebClient` es asíncrono y no bloqueante. Sin embargo, al invocar `inventoryClient.reduceStock(...)`, la llamada se procesa de forma **síncrona** en el hilo actual debido a la firma síncrona de la interfaz de Spring 6 (retorna un `String` directo en lugar de un `Mono<String>` o `Flux<String>`).

En aplicaciones tradicionales de Spring Boot, esto bloquearía un hilo pesado de Tomcat de forma ineficiente. Pero gracias a que la configuración [application.yaml](file:///D:/Proyectos/spring-boot-projects/microservice-ecommerce/order-service/src/main/resources/application.yaml) de este proyecto tiene habilitado:

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

1. La petición HTTP entrante a `placeOrder` es procesada por un **Hilo Virtual** (muy ligero).
2. Cuando el hilo llama a `inventoryClient.reduceStock(...)` y espera la respuesta HTTP, el runtime de Java desliga temporalmente el hilo virtual de su hilo físico portador (Carrier Thread).
3. El hilo físico queda libre para procesar otras peticiones, mientras el hilo virtual espera la respuesta de red.
4. Una vez llega la respuesta del inventario, el hilo virtual se monta nuevamente en un hilo físico y continúa la ejecución.

**Resultado**: Obtenemos el beneficio de escalabilidad masiva del desarrollo reactivo asíncrono (WebFlux) pero programando con un código imperativo síncrono limpio y fácil de leer.
