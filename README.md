# README — Proyecto Integrador Final: Sistema de Seguimiento de Promotores

Sistema web integral desarrollado en Java con Spring Boot para la gestión, geolocalización y supervisión en tiempo real de promotores educativos. Permite el control de visitas en terreno a instituciones educativas, registro de alumnos interesados, gestión de transporte operativo y análisis estadístico.

---

## 🛠️ Tecnologías Utilizadas

* **Lenguaje:** Java 17+
* **Framework Backend:** Spring Boot
* **Motor de Plantillas:** Thymeleaf
* **Seguridad:** Spring Security
* **Base de Datos & ORM:** Spring Data JPA / Hibernate
* **Estilos & UI:** CSS3, HTML5, integración de mapas interactivos para trazado GPS
* **Gestión de Dependencias:** Apache Maven

---

## 📂 Estructura del Proyecto

```text
Proyecto_integrador_final/
├── src/
│   ├── main/
│   │   ├── java/com/seguimientopromotor/
│   │   │   ├── controller/      # Controladores MVC y manejo de excepciones
│   │   │   ├── dto/             # Objetos de Transferencia de Datos (Request/Response)
│   │   │   ├── exception/       # Excepciones personalizadas del dominio
│   │   │   ├── model/           # Entidades JPA (Usuario, Visita, Alumno, Colegio, etc.)
│   │   │   ├── repository/      # Interfaces Spring Data JPA
│   │   │   ├── service/         # Servicios de negocio e implementaciones
│   │   │   └── util/            # Utilidades (Distritos de Lima, Helpers)
│   │   └── resources/
│   │       ├── static/          # Archivos estáticos (CSS, JS)
│   │       ├── templates/       # Plantillas Thymeleaf (Dashboard, Registro, GPS)
│   │       └── application.properties
│   └── test/                    # Pruebas unitarias e integración
├── mvnw / mvnw.cmd              # Wrapper de Maven
└── pom.xml                      # Configuración del proyecto y dependencias Maven
```


Módulos y Funcionalidades Principales

Seguimiento GPS en Tiempo Real: Visualización en mapa del desplazamiento y ubicación de los promotores en los distritos.

Gestión de Visitas: Programación, registro de estado, control de conflictos de agenda e historial de visitas a colegios.

Módulo de Alumnos e Instituciones: Padrón de colegios objetivo y captura de leads/alumnos prospecto.

Control de Transporte: Registro de vehículos, placas y estadísticas operativas de movilidad.

Alertas y Reportes: Módulo de notificaciones automáticas y panel de métricas consolidado.

Instalación y Configuración
Prerrequisitos

Java Development Kit (JDK) 17 o superior.

Base de datos relacional (MySQL/PostgreSQL) configurada.

PASOS:

Clonar el repositorio:
Bash
git clone <URL_DEL_REPOSITORIO>
cd Proyecto_integrador_final

Configurar la base de datos:
Ajusta las credenciales de conexión en src/main/resources/application.properties:

Properties

spring.datasource.url=jdbc:mysql://localhost:3306/nombre_base_datos
spring.datasource.username=tu_usuario
spring.datasource.password=tu_contrasena
spring.jpa.hibernate.ddl-auto=update
Ejecutar la aplicación:

En sistemas Unix/Linux/macOS:

Bash

./mvnw spring-boot:run

En Windows:

mvnw.cmd spring-boot:run
