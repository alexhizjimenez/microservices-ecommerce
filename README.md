# 🛒 E-Commerce Microservices Architecture

Bienvenido a la documentación principal del proyecto **E-Commerce Microservices**. Este sistema es una plataforma de comercio electrónico construida bajo una **Arquitectura de Microservicios** de alta escala, moderna y desacoplada, utilizando **Java 21**, **Spring Boot 4.1.0** y **Spring Cloud (v2025.1.2)**.

El sistema aprovecha tecnologías avanzadas como **Virtual Threads (Project Loom)** para alto rendimiento concurrente, **Spring Cloud Gateway WebFlux** como punto de entrada único, **Spring Cloud Config** para configuración centralizada y **HTTP Interfaces declarativas** para la comunicación síncrona inter-servicio.

---

## 🏗️ Arquitectura General del Sistema

El ecosistema sigue el patrón **Database per Service**, donde cada microservicio gestiona su propia base de datos especializada según su modelo de datos (NoSQL y SQL). Todos los componentes se comunican e integran mediante el servidor de descubrimiento (Eureka) y el API Gateway.

```mermaid
graph TD
    Client[Cliente / Postman / Frontend] -->|HTTP Requests| Gateway[API Gateway :9000]
    
    subgraph "Core Microservices Infrastructure"
        ConfigServer[Config Server :9999]
        ConfigRepo[(Repo Config-Data)]
        Eureka[Discovery Server :8761]
    end

    ConfigServer -.->|Fetch YMLs| ConfigRepo
    Gateway -.->|Load Config| ConfigServer
    ProductService -.->|Load Config| ConfigServer
    OrderService -.->|Load Config| ConfigServer
    InventoryService -.->|Load Config| ConfigServer

    Gateway -->|Discovery lb://PRODUCT-SERVICE| ProductService[Product Service :8080]
    Gateway -->|Discovery lb://ORDER-SERVICE| OrderService[Order Service :8081]
    Gateway -->|Discovery lb://INVENTORY-SERVICE| InventoryService[Inventory Service :8082]

    ProductService -.->|Register/Discover| Eureka
    OrderService -.->|Register/Discover| Eureka
    InventoryService -.->|Register/Discover| Eureka
    Gateway -.->|Register/Discover| Eureka

    OrderService -->|HTTP Interface / WebClient| InventoryService

    subgraph "Databases (Docker)"
        ProductService --> Mongo[(MongoDB :27017)]
        OrderService --> Postgre[(PostgreSQL :5433)]
        InventoryService --> MySQL[(MySQL :3306)]
    end

    style Gateway fill:#f96,stroke:#333,stroke-width:2px
    style Eureka fill:#f9f,stroke:#333,stroke-width:2px
    style ConfigServer fill:#ff9,stroke:#333,stroke-width:2px
    style OrderService fill:#bbf,stroke:#333,stroke-width:2px
    style InventoryService fill:#bfb,stroke:#333,stroke-width:2px
    style ProductService fill:#fbb,stroke:#333,stroke-width:2px
```

---

## 📋 Resumen de Módulos y Microservicios

| Proyecto / Módulo | Puerto | Base de Datos / Almacén | Función Principal |
| :--- | :--- | :--- | :--- |
| **`api-gateway`** | `9000` | N/A | Puerta de entrada única (API Gateway) con enrutamiento reactivo y balanceo de carga. |
| **`config-serve`** | `9999` | GitHub / Git Local | Servidor de configuración centralizado (Spring Cloud Config Server). |
| **`config-data`** | N/A | Archivos YAML | Repositorio de configuraciones (`api-gateway.yml`, `product-service.yml`, etc.). |
| **`discovery-server`** | `8761` | N/A | Servidor de Registro y Descubrimiento de Servicios (Netflix Eureka Server). |
| **`product-service`** | `8080` | **MongoDB** (`product-db`) | Catálogo y gestión CRUD de productos. |
| **`order-service`** | `8081` | **PostgreSQL** (`order-db`) | Gestión de pedidos/órdenes y comunicación síncrona con el inventario. |
| **`inventory-service`** | `8082` | **MySQL** (`inventory-db`) | Administración de existencias/stock por SKU. |

---

## 📦 Detalle de Proyectos y Dependencias Utilizadas

A continuación se describe en detalle qué hace cada proyecto y para qué sirve cada una de sus dependencias especificadas en sus archivos `pom.xml`.

---

### 1. 🌐 `api-gateway`
**Propósito**: Actúa como el único punto de entrada unificado para todas las peticiones externas. Redirige el tráfico entrante hacia los microservicios correspondientes (`PRODUCT-SERVICE`, `ORDER-SERVICE`, `INVENTORY-SERVICE`) resolviendo sus instancias dinámicamente con Eureka y aplicando balanceo de carga.

#### Dependencias:
* `spring-cloud-starter-gateway-server-webflux`: Proporciona la infraestructura de API Gateway reactiva basada en Spring WebFlux y Project Reactor para gestionar peticiones I/O no bloqueantes de alto rendimiento.
* `spring-cloud-starter-netflix-eureka-client`: Permite al Gateway registrarse en Eureka y descubrir las URLs/IPs dinámicas de los microservicios.
* `spring-cloud-starter-loadbalancer`: Habilita el balanceo de carga en el lado del cliente (`lb://SERVICE-NAME`) para distribuir el tráfico entre múltiples instancias.
* `spring-cloud-starter-config`: Permite obtener su archivo de configuración (`api-gateway.yml`) de forma centralizada desde el Config Server.
* `spring-boot-starter-actuator`: Expone endpoints de salud, métricas y diagnóstico de la puerta de enlace.
* `httpclient` (`org.apache.httpcomponents:httpclient`): Transporte cliente HTTP utilizado para la comunicación subyacente.
* `reactor-test` & `spring-boot-starter-actuator-test`: Utilidades para realizar pruebas unitarias y de integración sobre flujos reactivos.

---

### 2. ⚙️ `config-serve`
**Propósito**: Servidor de configuración distribuida (Spring Cloud Config Server). Proporciona a todos los demás microservicios sus propiedades de configuración externalizadas (`.yml`) centralizadas en un repositorio Git remoto o local.

#### Dependencias:
* `spring-cloud-config-server`: Habilita la capacidad de servidor de configuración para leer repositorios Git y exponer las propiedades vía HTTP REST.
* `spring-boot-starter-actuator`: Proporciona métricas y estado del servidor de configuración.
* `spring-boot-starter-actuator-test`: Dependencia para pruebas del módulo de salud/actuator.

---

### 3. 📂 `config-data`
**Propósito**: Repositorio de datos/archivos YAML de configuración (`api-gateway.yml`, `product-service.yml`, `order-service.yml`, `inventory-service.yml`). Contiene la configuración de puertos, cadenas de conexión a bases de datos, perfiles de Eureka y configuración de Virtual Threads.
* *(Este módulo es un repositorio de archivos de configuración externalizado y no posee dependencias Java)*.

---

### 4. 🔍 `discovery-server`
**Propósito**: Servidor de registro y descubrimiento de servicios basado en **Netflix Eureka Server**. Registra todas las instancias activas de los microservicios y permite que se descubran dinámicamente entre sí sin necesidad de cablear IPs o puertos estáticos.

#### Dependencias:
* `spring-cloud-starter-netflix-eureka-server`: Convierte la aplicación Spring Boot en un servidor Eureka Registry con panel visual web en el puerto `8761`.
* `httpclient` (`org.apache.httpcomponents:httpclient`): Cliente HTTP interno para peticiones de red.
* `spring-boot-starter-test`: Marco de pruebas para validar el contexto y funcionamiento del servidor.

---

### 5. 📦 `product-service`
**Propósito**: Microservicio encargado del catálogo de productos de la tienda online. Permite registrar nuevos productos, listarlos, consultarlos por ID, actualizarlos y eliminarlos.

#### Base de Datos: **MongoDB** (Puerto `27017`, Base de datos `product-db`).

#### Dependencias:
* `spring-boot-starter-data-mongodb`: Proporciona la integración NoSQL con MongoDB utilizando Spring Data Repositories y `MongoTemplate`.
* `spring-boot-starter-webmvc`: Marco MVC tradicional para crear controladores REST HTTP y gestionar peticiones del cliente.
* `spring-cloud-starter-config`: Conecta el microservicio al Config Server para descargar sus propiedades dinámicamente al iniciar.
* `spring-cloud-starter-netflix-eureka-client`: Registra la instancia de `product-service` en Eureka Server.
* `spring-boot-starter-validation`: Soporte para validación declarativa de datos de entrada en los DTOs (`@NotNull`, `@NotBlank`, `@Positive`, etc.).
* `mapstruct` (`org.mapstruct:mapstruct`): Generador de código para mapeo de entidades a DTOs y viceversa de forma ultra rápida en tiempo de compilación.
* `lombok`: Generación automática en código fuente de getters, setters, constructores, `toString` y patrones `@Builder`.
* `spring-boot-starter-actuator`: Habilita endpoints de salud y el refresco dinámico de beans etiquetados con `@RefreshScope`.
* `httpclient`: Cliente de red HTTP.
* Dependencias de test: `spring-boot-starter-data-mongodb-test`, `spring-boot-starter-webmvc-test`, `spring-boot-starter-validation-test`.

---

### 6. 🛒 `order-service`
**Propósito**: Microservicio encargado del proceso de ventas y compras. Al momento de procesar una orden, se comunica de manera síncrona con `inventory-service` utilizando **HTTP Interfaces (Spring 6)** y **WebClient** para verificar disponibilidad de stock y reducir las existencias antes de guardar la orden.

#### Base de Datos: **PostgreSQL** (Puerto `5433`, Base de datos `order-db`).

#### Dependencias:
* `spring-boot-starter-data-jpa`: Abstracción ORM con JPA / Hibernate para persistir órdenes y líneas de pedido en PostgreSQL.
* `postgresql` (`org.postgresql:postgresql`): Driver JDBC oficial para la conexión con PostgreSQL.
* `spring-boot-starter-webmvc`: Exposición de endpoints REST para la API de órdenes.
* `spring-boot-starter-webflux`: Incluye `WebClient` para comunicación HTTP síncrona/reactiva y creación de **Clientes HTTP Declarativos** (`@HttpExchange`).
* `spring-cloud-starter-config`: Descarga la configuración centralizada desde `config-serve`.
* `spring-cloud-starter-netflix-eureka-client`: Registro en Eureka para resolución de nombres de otros servicios (`INVENTORY-SERVICE`).
* `spring-boot-starter-validation`: Validación de payloads `OrderRequest`.
* `mapstruct` & `lombok-mapstruct-binding`: Mapeo eficiente y desacoplado entre Entidades y DTOs de orden.
* `lombok`: Reducción de código repetitivo boilerplate.
* `spring-boot-starter-actuator`: Monitoreo del servicio y endpoints de diagnóstico.
* `httpclient`: Cliente HTTP interno.
* Dependencias de test: `spring-boot-starter-data-jpa-test`, `spring-boot-starter-webflux-test`, `spring-boot-starter-webmvc-test`, `spring-boot-starter-validation-test`.

---

### 7. 🏭 `inventory-service`
**Propósito**: Microservicio encargado del control de inventario de la tienda. Registra las existencias disponibles de cada producto utilizando su código SKU y permite consultar y descontar existencias.

#### Base de Datos: **MySQL** (Puerto `3306`, Base de datos `inventory-db`).

#### Dependencias:
* `spring-boot-starter-data-jpa`: Persistencia de datos relacionales en MySQL mediante JPA e Hibernate.
* `mysql-connector-j`: Driver JDBC oficial para MySQL 8.
* `spring-boot-starter-webmvc`: Implementación de API REST HTTP.
* `spring-cloud-starter-config`: Integración con el servidor de configuración centralizado.
* `spring-cloud-starter-netflix-eureka-client`: Registro dinámico del servicio en Eureka.
* `spring-boot-starter-validation`: Validación de requests de inventario (`InventoryRequest`).
* `mapstruct`: Mapeo automático de DTOs <-> Entidades `Inventory`.
* `lombok`: Generación de constructores, getters/setters y builders.
* `spring-boot-starter-actuator`: Monitoreo y métricas.
* Dependencias de test: `spring-boot-starter-data-jpa-test`, `spring-boot-starter-webmvc-test`, `spring-boot-starter-validation-test`.

---

## 🎨 Patrones de Diseño y Arquitectura Aplicados

1. **Database per Service**: Cada microservicio administra en exclusiva su propio motor de base de datos optimizado para su negocio (**MongoDB** para Productos, **PostgreSQL** para Órdenes, **MySQL** para Inventario).
2. **API Gateway Pattern**: `api-gateway` actúa como punto único de acceso, abstrae la arquitectura interna al cliente externo y aplica enrutamiento dinámico.
3. **Externalized Centralized Configuration**: Todos los servicios obtienen sus variables de entorno y archivos YAML desde `config-serve` respaldado por `config-data`.
4. **Service Discovery & Registry**: Eureka Server resolución dinámica de ubicaciones (IPs/puertos) entre microservicios.
5. **Declarative HTTP Clients (Spring 6 HTTP Interfaces)**: `order-service` define la comunicación con `inventory-service` mediante interfaces Java anotadas con `@GetExchange` y `@PutExchange`, evitando código WebClient imperativo directo.
6. **Layered Architecture (N-Tier)**: Separación limpia de responsabilidades en cada servicio:
   * **Controller**: Endpoints REST HTTP.
   * **Service**: Lógica de negocio.
   * **Repository**: Acceso a datos (Spring Data JPA / MongoDB).
   * **DTO & Mapper**: Separación del modelo interno con MapStruct.
7. **Virtual Threads (Project Loom - Java 21)**: Habilitado en los microservicios con `spring.threads.virtual.enabled=true` para procesar peticiones concurrentes masivas de forma ultraligera.

---

## 🐳 Infraestructura Local (Docker Compose)

Las bases de datos necesarias para ejecutar los microservicios se inician de forma sencilla con Docker. El archivo [`docker-compose.yaml`](file:///D:/Proyectos/spring-boot-projects/microservice-ecommerce/docker-compose.yaml) levanta las siguientes instancias persistentes:

| Contenedor | Imagen | Puerto Host | Base de Datos |
| :--- | :--- | :--- | :--- |
| **`mongodb`** | `mongo:7.0.4` | `27017` | `product-db` |
| **`inventory-db`** | `mysql:8` | `3306` | `inventory-db` |
| **`order-db`** | `postgres:16-alpine` | `5433` | `order-db` |

### Iniciar Bases de Datos:
```bash
docker compose up -d
```

### Orden Recomendado de Inicio de Microservicios:
1. `docker compose up -d` (Bases de datos)
2. `config-serve` (Puerto `9999`)
3. `discovery-server` (Puerto `8761`)
4. `api-gateway` (Puerto `9000`)
5. `product-service` (Puerto `8080`), `inventory-service` (Puerto `8082`), `order-service` (Puerto `8081`)

---

## 🛣️ Descripción Completa de Rutas / Endpoints de la API

Todas las solicitudes de negocio deben realizarse preferentemente a través del **API Gateway (`http://localhost:9000`)**, aunque también pueden consumirse directamente en los puertos individuales de cada servicio.

---

### 1. 🛍️ Rutas del Microservicio de Productos (`product-service`)
* **Prefix vía Gateway**: `http://localhost:9000/api/v1/products`
* **Directo**: `http://localhost:8080/api/v1/products`

| Método HTTP | Ruta / Endpoint | Parámetros / Body | Resp. HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/products` | **Body (JSON)**: `ProductRequestDTO` (`name`, `description`, `price`, `sku`) | `201 Created` | Crea un nuevo producto en MongoDB y retorna el `ProductResponseDTO` con su `id` generado. |
| `GET` | `/api/v1/products` | Ninguno | `200 OK` | Obtiene la lista completa de todos los productos registrados. Retorna header `X-MAINTENENCE-MESSAGE`. |
| `GET` | `/api/v1/products/{id}` | **PathVariable**: `id` (String MongoDB ObjectId) | `200 OK` | Busca y retorna los detalles de un producto específico por su ID. |
| `PUT` | `/api/v1/products/{id}` | **PathVariable**: `id`<br>**Body (JSON)**: `ProductRequestDTO` | `200 OK` | Actualiza la información (nombre, descripción, precio, SKU) de un producto existente. |
| `DELETE` | `/api/v1/products/{id}` | **PathVariable**: `id` | `204 No Content` | Elimina permanentemente un producto de la base de datos por su ID. |

#### Ejemplo Payload `ProductRequestDTO`:
```json
{
  "name": "Laptop Gaming ASUS ROG",
  "description": "Intel Core i9, 32GB RAM, RTX 4080",
  "price": 2499.99,
  "sku": "LAP-ASUS-001"
}
```

---

### 2. 📋 Rutas del Microservicio de Pedidos (`order-service`)
* **Prefix vía Gateway**: `http://localhost:9000/api/v1/order`
* **Directo**: `http://localhost:8081/api/v1/order`

| Método HTTP | Ruta / Endpoint | Parámetros / Body | Resp. HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/order` | **Body (JSON)**: `OrderRequest` (`orderItems`: lista de `sku`, `price`, `quantity`) | `201 Created` | Procesa una nueva orden. Valida síncronamente la disponibilidad de stock en `inventory-service` y reduce las existencias antes de guardar la orden en PostgreSQL. |
| `GET` | `/api/v1/order` | Ninguno | `200 OK` | Retorna el listado completo de todas las órdenes de compra registradas con sus ítems. |
| `GET` | `/api/v1/order/{id}` | **PathVariable**: `id` (Long) | `200 OK` | Consulta y retorna una orden específica filtrada por su ID numérico. |
| `DELETE` | `/api/v1/order/{id}` | **PathVariable**: `id` (Long) | `204 No Content` | Elimina el registro de una orden de compra por su ID. |

#### Ejemplo Payload `OrderRequest`:
```json
{
  "orderItems": [
    {
      "sku": "LAP-ASUS-001",
      "price": 2499.99,
      "quantity": 1
    },
    {
      "sku": "MOUSE-LOGI-002",
      "price": 49.99,
      "quantity": 2
    }
  ]
}
```

---

### 3. 📦 Rutas del Microservicio de Inventario (`inventory-service`)
* **Prefix vía Gateway**: `http://localhost:9000/api/v1/inventory`
* **Directo**: `http://localhost:8082/api/v1/inventory`

| Método HTTP | Ruta / Endpoint | Parámetros / Body | Resp. HTTP | Descripción |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/inventory/{sku}` | **PathVariable**: `sku` (String)<br>**QueryParam**: `quantity` (Integer) | `200 OK` | Verifica si existe suficiente stock para un producto dado (`true` o `false`). |
| `POST` | `/api/v1/inventory` | **Body (JSON)**: `InventoryRequest` (`sku`, `quantity`) | `201 Created` | Agrega un nuevo registro de stock/inventario para un código SKU. |
| `GET` | `/api/v1/inventory` | Ninguno | `200 OK` | Obtiene el catálogo completo de existencias e inventario. |
| `PUT` | `/api/v1/inventory/{id}` | **PathVariable**: `id` (Long)<br>**Body (JSON)**: `InventoryRequest` | `200 OK` | Actualiza un registro de inventario existente por su ID. |
| `PUT` | `/api/v1/inventory/reduce/{sku}` | **PathVariable**: `sku` (String)<br>**QueryParam**: `quantity` (Integer) | `200 OK` | Descuenta la cantidad especificada del stock disponible de un SKU. |
| `DELETE` | `/api/v1/inventory/{id}` | **PathVariable**: `id` (Long) | `204 No Content` | Elimina un registro de inventario por su ID. |

#### Ejemplo Payload `InventoryRequest`:
```json
{
  "sku": "LAP-ASUS-001",
  "quantity": 50
}
```

---

### 4. 📊 Rutas de Gestión, Configuración y Descubrimiento

| Servicio / Módulo | URL / Endpoint | Descripción |
| :--- | :--- | :--- |
| **Discovery Server** | `http://localhost:8761` | Panel de control web visual de Netflix Eureka para monitorear microservicios registrados. |
| **Config Server** | `http://localhost:9999/{service-name}/default` | Consulta la configuración en formato JSON para un servicio (ej. `/product-service/default`). |
| **Actuator Health** | `http://localhost:{puerto}/actuator/health` | Estado de salud individual de cada microservicio. |
| **Actuator Refresh** | `POST http://localhost:{puerto}/actuator/refresh` | Refresca las propiedades dinámicas anotadas con `@RefreshScope` sin reiniciar el servicio. |
