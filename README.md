# Microservices E-Commerce 🛒

Este proyecto es una aplicación de comercio electrónico basada en una **Arquitectura de Microservicios** altamente escalable, desarrollada con **Spring Boot (v3.x / v4.x)** y **Java 21**. Cada microservicio está diseñado bajo principios de desacoplamiento máximo y alto rendimiento, aprovechando tecnologías como **Virtual Threads (Project Loom)** y comunicación reactiva con **Spring WebFlux (WebClient)**.

---

## 🏗️ Arquitectura General del Sistema

El proyecto implementa una arquitectura distribuida donde cada microservicio tiene su propio dominio de negocio y almacén de datos (Patrón **Database per Service**).

```mermaid
graph TD
    Client[Cliente / Postman] -->|HTTP Requests| ProductService[Product Service :8080]
    Client -->|HTTP Requests| OrderService[Order Service :8081]
    Client -->|HTTP Requests| InventoryService[Inventory Service :8082]

    subgraph "Service Registry"
        Eureka[Discovery Server :8761]
    end

    ProductService -.->|Register/Discover| Eureka
    OrderService -.->|Register/Discover| Eureka
    InventoryService -.->|Register/Discover| Eureka

    OrderService -->|WebClient HTTP Interface| InventoryService

    subgraph "Databases (Docker)"
        ProductService --> Mongo[(MongoDB :27017)]
        OrderService --> Postgre[(PostgreSQL :5433)]
        InventoryService --> MySQL[(MySQL :3306)]
    end

    style Eureka fill:#f9f,stroke:#333,stroke-width:2px
    style OrderService fill:#bbf,stroke:#333,stroke-width:2px
    style InventoryService fill:#bfb,stroke:#333,stroke-width:2px
    style ProductService fill:#fbb,stroke:#333,stroke-width:2px
```

---

## 📦 Detalle de los Microservicios

| Microservicio | Puerto | Base de Datos | Responsabilidad |
| :--- | :--- | :--- | :--- |
| **`discovery-server`** | `8761` | N/A | Servidor de Registro y Descubrimiento de Servicios (Netflix Eureka Server). |
| **`product-service`** | `8080` | **MongoDB** (`product-db`) | Creación, gestión y listado de productos de la tienda. |
| **`order-service`** | `8081` | **PostgreSQL** (`order-db`) | Creación de pedidos. Se comunica de forma síncrona con el servicio de inventario para validar y reducir stock. |
| **`inventory-service`** | `8082` | **MySQL** (`inventory-db`) | Control del stock de productos mediante el SKU. |

---

## 🎨 Patrones de Diseño & Arquitectura Aplicada

### 1. Database per Service
Cada microservicio es dueño de su propio esquema de base de datos. Esto evita el acoplamiento a nivel de base de datos y permite elegir el motor de datos más óptimo para cada dominio:
* **Product Service**: Usa **MongoDB** (NoSQL) porque los productos tienen atributos dinámicos y flexibles.
* **Order Service**: Usa **PostgreSQL** (SQL) para garantizar consistencia ACID al guardar órdenes complejas.
* **Inventory Service**: Usa **MySQL** (SQL) para el control estructurado y seguro de existencias.

### 2. Capas N-Tier (Layered Architecture)
A nivel de código interno, cada servicio está organizado bajo el patrón de arquitectura por capas para asegurar la separación de conceptos:
* **Controller (Capa de Presentación)**: Expone las APIs REST.
* **Service (Capa de Negocio)**: Contiene las reglas del negocio.
* **Repository (Capa de Datos)**: Abstracción de base de datos usando Spring Data.
* **DTO & Mapper**: Separación de las entidades de base de datos del modelo JSON externo usando **MapStruct**.

### 3. Declarative HTTP Clients (Http Interfaces)
En lugar de acoplar el código con llamadas directas e imperativas usando `WebClient` o `RestTemplate`, `order-service` utiliza el patrón de **Clientes HTTP Declarativos** (Spring 6 HTTP Interfaces), delegando la generación del cliente REST a Spring mediante proxies basados en interfaces.

### 4. Service Discovery (Discovery & Registry)
El servidor **Eureka** mantiene un directorio dinámico de todas las instancias activas de los microservicios, permitiendo la resolución de nombres y el balanceo de carga en entornos en la nube.

---

## ⚡ Rendimiento Avanzado: Virtual Threads

Todos los microservicios tienen activado el soporte nativo para **Hilos Virtuales (Project Loom)** introducido en Java 21:

```yaml
spring:
  threads:
    virtual:
      enabled: true
```

**¿Por qué es importante?**
Tradicionalmente, Spring MVC asigna un hilo del sistema operativo por petición (hilos pesados). Al activar los Hilos Virtuales, Spring Boot puede manejar millones de peticiones concurrentes simultáneas de forma ultra-ligera sin agotar la memoria del servidor, maximizando la eficiencia de las operaciones I/O de bloqueo (como las llamadas JPA y consultas a bases de datos).

---

## 🐳 Infraestructura (Docker Compose)

Las bases de datos requeridas se inician localmente mediante Docker. El archivo [docker-compose.yaml](file:///D:/Proyectos/spring-boot-projects/microservice-ecommerce/docker-compose.yaml) levanta las siguientes instancias persistentes:

* **MongoDB**: Puerto `27017`
* **MySQL** (Inventory): Puerto `3306`
* **PostgreSQL** (Orders): Puerto `5433`

Para iniciar los contenedores de base de datos, ejecuta:
```bash
docker compose up -d
```

---

## 📖 Documentación Específica

Para conocer en detalle cómo se implementó la comunicación reactiva usando **WebClient de WebFlux** y el patrón de cliente HTTP declarativo en el servicio de órdenes, consulta:

👉 **[README de order-service](file:///D:/Proyectos/spring-boot-projects/microservice-ecommerce/order-service/README.md)**
