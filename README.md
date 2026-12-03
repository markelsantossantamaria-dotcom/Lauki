# Reto 03: Mapeando el Caos (LAUKI)

![Java 21](https://img.shields.io/badge/Java-21_LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring Boot 3.2](https://img.shields.io/badge/Spring_Boot-3.2.4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Hibernate-JPA_6-59666C?style=for-the-badge&logo=hibernate&logoColor=white)
![Spring Security 6](https://img.shields.io/badge/Spring_Security-6.x-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-SSR-005F0F?style=for-the-badge&logo=thymeleaf&logoColor=white)
![Bootstrap 5](https://img.shields.io/badge/Bootstrap-5.3-7952B3?style=for-the-badge&logo=bootstrap&logoColor=white)
![MySQL 8](https://img.shields.io/badge/MySQL-8.0.36-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white)
![JUnit 5](https://img.shields.io/badge/JUnit-5_&_Mockito-25A162?style=for-the-badge&logo=junit5&logoColor=white)

> **Centro Educativo:** Zabalburu Ikastetxea — 2º DAW (Desarrollo de Aplicaciones Web)  
> **Metodología Pedagógica:** Aprendizaje Colaborativo Basado en Retos (**ETHAZI**)  
> **Validación Interciclos:** CFGS ASIR (Administración de Sistemas Informáticos en Red)  
> **Estado del Software:** Release **v1.0** · Arquitectura Multi-Periodo de 8 Tablas, Cierre de Periodo, Perfil Multimedia, Suite QA y CI/CD Docker

---

## 1. Descripción General

**Lauki** es una plataforma web ágil diseñada para la autoorganización de equipos de estudiantes bajo la metodología **ETHAZI** y la gestión académica integral por parte del equipo docente. Combina tableros Kanban interactivos con titularidad individual obligatoria y auditoría inmutable de bloqueos, junto a un panel de administración multi-curso que cubre desde el alta de promociones hasta el cierre de periodo anual con creación automática de cursos superiores y purga recursiva de historiales obsoletos.

---

## 2. Despliegue Rápido

### Producción / Entrega Docker (`docker-compose.prod.yml`)
Levanta MySQL `8.0.36`, Adminer `4.8.1` y la aplicación Spring Boot compilada en contenedor multi-stage:

```bash
cp .env.example .env
docker compose -f docker-compose.prod.yml up -d --build
```

- **Aplicación:** `http://localhost:8080/login`
- **Adminer:** `http://localhost:3307`
- **Admin inicial (`DataInitializer`):** `admin@zabalburu.org` / `admin123`
- **CI/CD automático:** Cada `push` a `main` recompila y redespliega automáticamente en la MV AlmaLinux mediante `.github/workflows/deploy.yml` (runner *self-hosted*).

### Desarrollo Local (`application-dev.yml`)
```bash
./mvnw clean spring-boot:run
```

---

## 3. Flujo Operativo del Sistema

```mermaid
flowchart TD
    A["🔐 Login Unificado (/login)\nSpring Security 6 + BCrypt"] --> B{"¿Rol del Usuario?"}

    B -->|"ADMINISTRADOR"| C["🛠️ Panel Docente (/admin/panel)\nContadores dinámicos en tiempo real"]
    B -->|"ESTUDIANTE"| D["🏠 Inicio Estudiante (/estudiante/inicio)\nTablero · Mi Equipo · Fases · Historial"]

    C --> C1["📚 Cursos (/admin/cursos)\nFormato Xº XXXX · Periodo YYYY/YYYY · Borrado 2 pasos"]
    C --> C2["👥 Usuarios (/admin/usuarios)\nEstudiantes/Admins · Validaciones · Responsive"]
    C --> C3["🚩 Retos (/admin/retos)\nÚnico reto ACTIVO por curso · Inicio/Cierre 2 pasos"]
    C --> C4["🧩 Grupos (/admin/grupos)\n3 Fases automáticas · Edición · Miembros"]
    C --> C5["🔁 Cierre de Periodo (/admin/promocion)\nPromoción 1º→2º · Fin de ciclo · Purga recursiva"]

    D --> E["📋 Tablero Kanban (/estudiante/tablero)\n5 Columnas · Filtro por fase · Drag & Drop REST"]
    E --> F{"¿Mover tarjeta?"}
    F -->|"Sin responsable"| G["⛔ HTTP 400 (ErrorResponse)\nToast de aviso"]
    F -->|"A BLOQUEADA"| H["⚠️ Modal Motivo Obligatorio\nRegistro inmutable en log_tareas"]
    F -->|"Otra columna"| I["⏱️ Captura automática de tiempos\nRegistro TRANSICION en log_tareas"]

    C3 -.->|"Finalizar Reto"| J["🕒 Historial Solo Lectura (/estudiante/historial)\nTableros congelados curso tras curso"]
    A -.-> P["👤 Perfil Propio (/perfil/**)\nFoto JPG/PNG/WEBP · Cambio de contraseña · Tema Claro/Oscuro"]
```

---

## 4. Documentación Técnica (`documents/`)

```text
documents/
├── Modelo_de_Base_de_Datos.md              # [R4] Esquema real de 8 tablas, JPA LAZY y consultas
├── Especificacion_Casos_de_Uso.md          # [R1-R5] 10 Casos de Uso IEEE 830 (CU-01 a CU-10)
├── Especificacion_Historias_de_Usuario.md  # [R1-R6] 16 Historias de Usuario con criterios BDD (US-01 a US-16)
└── Metodologia_Git_y_Commits_Semanticos.md # [R6] GitFlow Ligero, Conventional Commits y Checklist DoD
```

| Documento | Estándar | Contenido Principal | Enlace |
| :--- | :--- | :--- | :---: |
| **Modelo de Base de Datos** | ER & JPA 6 | 8 tablas (`cursos`, `usuarios`, `retos`, `grupos`, `miembros_grupos`, `fases`, `tareas`, `log_tareas`), `periodo_academico`, foto de perfil `MEDIUMBLOB` y consultas JPA. | 📄 **[Ver](documents/Modelo_de_Base_de_Datos.md)** |
| **Casos de Uso** | IEEE 830 | `CU-01` a `CU-10`: autenticación, panel admin completo, Kanban, bloqueos, historial, cierre de periodo y perfil propio. | 📄 **[Ver](documents/Especificacion_Casos_de_Uso.md)** |
| **Historias de Usuario** | Backlog + BDD | `US-01` a `US-16` con criterios *Dado / Cuando / Entonces* actualizados al alcance final. | 📄 **[Ver](documents/Especificacion_Historias_de_Usuario.md)** |
| **Metodología Git y QA** | GitFlow + Conventional Commits | Ramas, alcances oficiales, fases completadas, checklist DoD y chuleta de emergencia. | 📄 **[Ver](documents/Metodologia_Git_y_Commits_Semanticos.md)** |

---

## 5. Funcionalidades Principales

1. **Panel de Administración Multi-Periodo (`/admin/**`):**
   - **Cursos:** Normalización automática `Xº XXXX`, validación de periodos académicos consecutivos (`YYYY/YYYY`), ordenación inteligente de activos/inactivos y borrado seguro con doble confirmación en 2 pasos.
   - **Usuarios:** Gestión separada por pestañas (*Estudiantes* / *Administradores*), validación en cliente y servidor (correo y contraseña), tabla responsive mediante `@container` y control de acceso `activo`.
   - **Retos:** Control estricto de un único reto `ACTIVO` por curso (`RetoActivoExistenteEnCursoException`), ordenación numérica natural descendente, persistencia de acordeones/scroll y modales de doble confirmación para *Iniciar*, *Finalizar* y *Eliminar*.
   - **Grupos:** Generación automática de 3 fases base al crear cada equipo, edición de grupo, control de duplicados por reto y gestión de integrantes.
   - **Cierre de Periodo (`/admin/promocion`):** Promoción masiva de 1º creando automáticamente el curso de 2º del siguiente periodo, gestión de *Repetidor*, *Cambio de ciclo formativo* y *Baja académica*, y cierre terminal de 2º con purga recursiva condicional e irreversible en 2 pasos.
2. **Tablero Kanban Interactivo y Auditoría (`/estudiante/tablero`):**
   - 5 columnas (`PENDIENTE`, `EN_PROGRESO`, `BLOQUEADA`, `EN_SUPERVISION`, `COMPLETADA`) con Drag & Drop HTML5 sobre `POST /estudiante/tareas/{id}/mover`, titularidad individual obligatoria, captura automática de tiempos, bloqueo con motivo obligatorio y comentarios en `log_tareas`.
3. **Equipo ETHAZI, Fases e Historial Solo Lectura:**
   - Edición en línea de roles colaborativos (`GESTOR`, `ANALISTA`, `DESARROLLADOR`, `COLABORADOR`), gestión de fases (impidiendo eliminar fases con tareas) y consulta inmutable de retos finalizados.
4. **Perfil Propio y Experiencia de Usuario (`layout.html`, `styles.css`, `main.js`):**
   - Cambio de contraseña propia y foto de perfil (`JPG/PNG/WEBP` ≤ 2 MB con validación de firma binaria y actualización sin recarga).
   - Modo claro/oscuro, acentos (`magenta`/`cyan`), sidebar colapsable, selectores personalizados flotantes, notificaciones toast unificadas y JavaScript de vistas admin centralizado en `main.js`.

---

## 6. Stack Tecnológico y Arquitectura

| Capa | Tecnología | Detalle en Lauki |
| :--- | :--- | :--- |
| **Backend** | Java 21 LTS · Spring Boot 3.2.4 | Controladores MVC + `TareaApiController` REST + `GlobalExceptionHandler` (`ErrorResponse`). |
| **Seguridad** | Spring Security 6 · BCrypt | RBAC (`ADMINISTRADOR` / `ESTUDIANTE`), CSRF, `DataInitializer` con auto-cifrado BCrypt. |
| **Persistencia** | Spring Data JPA · Hibernate 6 · MySQL 8.0.36 | 8 entidades con claves simples `Integer`, relaciones `FetchType.LAZY` y proyección a DTO Records (`Mapper`) dentro de `@Transactional`. |
| **Frontend** | Thymeleaf 3 + Layout Dialect · Bootstrap 5.3 · Vanilla JS | Plantillas limpias sin scripts inline en admin, lógica unificada en `static/js/main.js`, diseño responsive con Container Queries. |
| **Calidad (QA)** | JUnit 5 · Mockito · Spring MockMvc | Tests unitarios de servicios (`KanbanTareaServiceTest`, `PromocionPeriodoServiceTest`, `AdminCursoUsuarioServiceTest`, `AdminCursoUsuarioOrdenEliminacionTest`, `AdminGrupoRetoServiceTest`, `AdminGrupoRetoServiceRetosTest`, `EquipoFaseServiceTest`) y tests slice `@WebMvcTest` (`AdminControllerTest`, `TableroControllerTest`, `PerfilControllerTest`). |
| **DevOps / CI-CD** | Docker · Docker Compose · GitHub Actions | `Dockerfile` multi-stage, `docker-compose.prod.yml` (MySQL + Adminer + Lauki), perfiles `dev`/`prod` y despliegue automático en AlmaLinux. |

---

## 7. Posibles Evoluciones Futuras

- [ ] **Métricas de Flujo:** Gráficos *Cumulative Flow Diagram* (CFD) y *Burndown Chart* a partir de las marcas temporales ya persistidas en `tareas` y `log_tareas`.
- [ ] **Notificaciones en Tiempo Real:** Avisos vía WebSockets ante bloqueos o menciones en comentarios.
- [ ] **Exportación Docente:** Informes PDF/CSV por equipo y reto para evaluación ETHAZI.
- [ ] **Modularización JS:** División de `main.js` en módulos ES una vez cerrada la integración de todo el equipo.

---

## 8. Autoría

Proyecto desarrollado por el equipo de **2º DAW** en **Zabalburu Ikastetxea** (Bilbao, Bizkaia) dentro del Reto 03: *Mapeando el Caos*.

- **Institución:** [Zabalburu Ikastetxea](https://www.zabalburu.org/)
- **Ciclo Formativo:** CFGS Desarrollo de Aplicaciones Web (DAW)
- **Repositorio:** [GitHub - Lauki](https://github.com/ander-zabalburu/Lauki)
