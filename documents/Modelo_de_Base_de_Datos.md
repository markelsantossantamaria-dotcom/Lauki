# 🗄️ Modelo de Base de Datos Relacional: "Mapeando el Caos" (Lauki)

> **Proyecto:** Reto 03 — Mapeando el Caos (**Lauki**)  
> **Centro:** Zabalburu Ikastetxea — 2º DAW (Metodología ETHAZI)  
> **Arquitectura de Persistencia:** **8 Tablas Relacionales** con Claves Simples (`Integer id`), Soporte Multi-Periodo y Purga Recursiva  
> **Tecnologías:** Spring Boot 3.2.4 + Spring Data JPA (Hibernate 6) + MySQL 8.0.36 (`utf8mb4`)  
> **Paquete Base:** `org.zabalburu.lauki`

---

## 1. Diagrama Entidad-Relación (ER) — 8 Tablas

El modelo relacional de **Lauki** está estructurado en **8 tablas exactas**, todas con clave primaria simple autoincremental (`INT AUTO_INCREMENT` / `Integer id` en Java):

1. **Soporte Multi-Periodo (`cursos` y `usuarios`):** Cada curso combina un nombre normalizado (`Xº XXXX`) y su `periodo_academico` (`YYYY/YYYY`) con restricción de unicidad compuesta `UNIQUE(nombre, periodo_academico)`. Esto permite mantener promociones de varios años escolares y ejecutar cierres de periodo con creación automática del curso superior (`1º → 2º`).
2. **Unificación de Equipo, Tablero e Historial (`grupos.id_reto`):** Cada `grupo` pertenece a un `reto` y actúa como el Tablero Kanban del equipo. Al pasar un reto a `FINALIZADO`, el grupo, sus fases, tareas y filas en `miembros_grupos` permanecen accesibles como historial en modo solo lectura.
3. **Purga Recursiva y Preservación Condicional:** Al cerrar un curso terminal (`2º`), el servicio `PromocionPeriodoService` elimina en orden de integridad referencial los historiales que ya no necesita ningún alumno activo; si un egresado compartió equipo con un repetidor, queda inactivo (`activo = false`, `id_curso = null`) hasta que el repetidor finalice el ciclo.
4. **Perfil Multimedia Integrado:** La tabla `usuarios` almacena de forma opcional la foto de perfil binaria (`MEDIUMBLOB`), su tipo MIME validado y un timestamp de versión para invalidación de caché HTTP.

```mermaid
erDiagram
    CURSOS ||--o{ USUARIOS : "id_curso (nullable en ADMIN o sin asignar)"
    CURSOS ||--o{ RETOS : "id_curso"

    RETOS ||--o{ GRUPOS : "id_reto (1 Grupo = 1 Tablero del Reto)"
    GRUPOS ||--o{ MIEMBROS_GRUPOS : "id_grupo"
    USUARIOS ||--o{ MIEMBROS_GRUPOS : "id_usuario"

    GRUPOS ||--o{ FASES : "id_grupo"
    FASES ||--o{ TAREAS : "id_fase"

    USUARIOS ||--o{ TAREAS : "id_asignado (responsable individual)"
    TAREAS ||--o{ LOG_TAREAS : "id_tarea"
    USUARIOS ||--o{ LOG_TAREAS : "id_usuario (autor)"

    CURSOS {
        int id PK
        string nombre "Formato Xº XXXX (Ej: 2º DAW)"
        string periodo_academico "YYYY/YYYY · UNIQUE(nombre, periodo_academico)"
        boolean activo "Default TRUE"
    }

    USUARIOS {
        int id PK
        int id_curso FK "Nullable para ADMIN, repetidores o cambios de ciclo"
        string nombre
        string correo "UNIQUE"
        string contrasena "Hash BCrypt"
        string rol_sistema "ADMINISTRADOR, ESTUDIANTE"
        boolean activo "Default TRUE (UserDetails.isEnabled)"
        mediumblob foto_perfil "Nullable · Máx. 2 MB"
        string foto_perfil_tipo "Nullable · image/jpeg, image/png, image/webp"
        bigint foto_perfil_version "Nullable · Timestamp para cache-busting"
    }

    RETOS {
        int id PK
        int id_curso FK
        string nombre
        text descripcion
        string estado_reto "ACTIVO, INACTIVO, FINALIZADO"
    }

    GRUPOS {
        int id PK "Representa al Equipo y su Tablero Kanban"
        int id_reto FK "Nullable para grupos sin reto asociado"
        string nombre "Ej: Equipo 1"
        timestamp fecha_creacion
    }

    MIEMBROS_GRUPOS {
        int id PK "PK simple autoincremental"
        int id_grupo FK "UNIQUE(id_grupo, id_usuario)"
        int id_usuario FK
        string rol_en_grupo "Enum: GESTOR, ANALISTA, DESARROLLADOR, COLABORADOR"
    }

    FASES {
        int id PK
        int id_grupo FK
        string nombre_fase "3 fases creadas por defecto al crear el Grupo"
        int orden
    }

    TAREAS {
        int id PK
        int id_fase FK
        int id_asignado FK "Nullable en PENDIENTE, obligatorio al avanzar"
        string titulo
        text descripcion
        string estado_tarea "PENDIENTE, EN_PROGRESO, BLOQUEADA, EN_SUPERVISION, COMPLETADA"
        timestamp fecha_creacion_real
        timestamp fecha_inicializacion "Nullable"
        timestamp fecha_finalizacion_esperada "Nullable"
        timestamp fecha_finalizacion_real "Nullable"
    }

    LOG_TAREAS {
        int id PK
        int id_tarea FK
        int id_usuario FK
        string tipo_evento "CREACION, TRANSICION, BLOQUEO, COMENTARIO"
        string estado_anterior "Nullable"
        string estado_nuevo "Nullable"
        text comentario "Obligatorio en BLOQUEO y COMENTARIO"
        timestamp fecha_registro
    }
```

---

## 2. Diccionario de las 8 Tablas y Mapeo JPA

> [!TIP]
> **Compatibilidad Linux / Docker (ASIR):** Todas las anotaciones `@Table(name = "...")` usan nombres en minúsculas y plural (`cursos`, `usuarios`, `retos`, `grupos`, `miembros_grupos`, `fases`, `tareas`, `log_tareas`) con juego de caracteres `utf8mb4_unicode_ci` para garantizar portabilidad total sobre MySQL 8 en Linux.

### 2.1. `cursos` (`Curso.java` · `@Table(name = "cursos")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Identificador único del curso académico. |
| `nombre` | `VARCHAR(100)` | `String` | `NOT NULL` | Nombre normalizado en formato `Xº XXXX` en mayúsculas (ej. `1º DAW`, `2º ASIR`). |
| `periodo_academico` | `VARCHAR(9)` | `String` | `NULL`, `UNIQUE(nombre, periodo_academico)` | Periodo lectivo consecutivo `YYYY/YYYY` (ej. `2026/2027`). |
| `activo` | `BOOLEAN` | `boolean` | `NOT NULL` | Distingue promociones activas frente a cursos históricos archivados. |

### 2.2. `usuarios` (`Usuario.java` · `@Table(name = "usuarios")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Identificador único del usuario. |
| `id_curso` | `INT` | `Curso` (`@ManyToOne LAZY`) | `NULL, FOREIGN KEY (cursos.id)` | Nulo en `ADMINISTRADOR`, repetidores desasignados, cambios de ciclo o bajas. |
| `nombre` | `VARCHAR(100)` | `String` | `NOT NULL` | Nombre y apellidos del docente o estudiante. |
| `correo` | `VARCHAR(150)` | `String` | `UNIQUE NOT NULL` | Correo institucional validado, usado como username en `/login`. |
| `contrasena` | `VARCHAR(255)` | `String` | `NOT NULL` | Hash cifrado con `BCryptPasswordEncoder` (auto-cifrado por `DataInitializer` si entra en texto plano). |
| `rol_sistema` | `VARCHAR(20)` | `RolSistema` (Enum) | `NOT NULL` | `ADMINISTRADOR` o `ESTUDIANTE`. |
| `activo` | `BOOLEAN` | `boolean` | `NOT NULL DEFAULT TRUE` | Si es `false`, Spring Security impide su login, pero su nombre se conserva en historiales activos. |
| `foto_perfil` | `MEDIUMBLOB` | `byte[]` (`@Lob`) | `NULL` | Contenido binario de la foto de perfil (máx. 2 MB, validado por firma mágica). |
| `foto_perfil_tipo` | `VARCHAR(50)` | `String` | `NULL` | Tipo MIME permitido (`image/jpeg`, `image/png`, `image/webp`). |
| `foto_perfil_version` | `BIGINT` | `Long` | `NULL` | Timestamp en milisegundos usado en `/usuarios/{id}/foto?v=...`. |

### 2.3. `retos` (`Reto.java` · `@Table(name = "retos")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Identificador único del reto. |
| `id_curso` | `INT` | `Curso` (`@ManyToOne LAZY`) | `NOT NULL, FOREIGN KEY (cursos.id)` | Curso académico en el que se imparte el reto. |
| `nombre` | `VARCHAR(150)` | `String` | `NOT NULL` | Título del reto (ej. `Reto 03: Mapeando el Caos`). Ordenado naturalmente de mayor a menor número. |
| `descripcion` | `TEXT` | `String` | `NOT NULL` | Enunciado y objetivos del reto. |
| `estado_reto` | `VARCHAR(20)` | `EstadoReto` (Enum) | `NOT NULL` | `ACTIVO` (máx. 1 por curso), `INACTIVO` (preparado para iniciar), `FINALIZADO` (histórico solo lectura). |

### 2.4. `grupos` (`Grupo.java` · `@Table(name = "grupos")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Identificador único del grupo/tablero Kanban. |
| `id_reto` | `INT` | `Reto` (`@ManyToOne LAZY`) | `NULL, FOREIGN KEY (retos.id)` | Reto asociado al equipo y su tablero. |
| `nombre` | `VARCHAR(100)` | `String` | `NOT NULL` | Nombre del equipo (único por reto sin distinguir mayúsculas, ej. `Equipo 1`). |
| `fecha_creacion` | `TIMESTAMP` | `LocalDateTime` | `NOT NULL` | Fecha y hora de creación del grupo. |

### 2.5. `miembros_grupos` (`MiembroGrupo.java` · `@Table(name = "miembros_grupos")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Clave primaria simple (sin `@EmbeddedId`). |
| `id_grupo` | `INT` | `Grupo` (`@ManyToOne LAZY`) | `NOT NULL, FOREIGN KEY (grupos.id)` | Grupo/tablero al que pertenece el alumno. |
| `id_usuario` | `INT` | `Usuario` (`@ManyToOne LAZY`) | `NOT NULL, FOREIGN KEY (usuarios.id)` | Estudiante integrante del equipo. |
| `rol_en_grupo` | `VARCHAR(20)` | `RolEnGrupo` (Enum) | `NULL` | Etiqueta visual ETHAZI: `GESTOR`, `ANALISTA`, `DESARROLLADOR`, `COLABORADOR`. |

> [!NOTE]
> Restricción de unicidad en JPA: `@UniqueConstraint(columnNames = {"id_grupo", "id_usuario"})`. Además, el servicio impide que un estudiante pertenezca a dos grupos distintos del mismo reto.

### 2.6. `fases` (`Fase.java` · `@Table(name = "fases")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Identificador único de la fase. |
| `id_grupo` | `INT` | `Grupo` (`@ManyToOne LAZY`) | `NOT NULL, FOREIGN KEY (grupos.id)` | Grupo/tablero propietario de la fase. |
| `nombre_fase` | `VARCHAR(100)` | `String` | `NOT NULL` | Nombre de la etapa (por defecto: `Análisis y Diseño`, `Desarrollo`, `Pruebas y Despliegue`). |
| `orden` | `INT` | `Integer` | `NOT NULL` | Orden numérico ascendente de visualización (`>= 1`). |

### 2.7. `tareas` (`Tarea.java` · `@Table(name = "tareas")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Identificador único de la tarea. |
| `id_fase` | `INT` | `Fase` (`@ManyToOne LAZY`) | `NOT NULL, FOREIGN KEY (fases.id)` | Fase a la que pertenece la tarea. |
| `id_asignado` | `INT` | `Usuario` (`@ManyToOne LAZY`) | `NULL, FOREIGN KEY (usuarios.id)` | Responsable individual (obligatorio para salir de `PENDIENTE` y bloqueos). |
| `titulo` | `VARCHAR(200)` | `String` | `NOT NULL` | Título descriptivo de la tarea. |
| `descripcion` | `TEXT` | `String` | `NULL` | Detalle técnico editable desde el tablero. |
| `estado_tarea` | `VARCHAR(25)` | `EstadoTarea` (Enum) | `NOT NULL` | `PENDIENTE`, `EN_PROGRESO`, `BLOQUEADA`, `EN_SUPERVISION`, `COMPLETADA`. |
| `fecha_creacion_real` | `TIMESTAMP` | `LocalDateTime` | `NOT NULL, updatable = false` | Momento exacto de creación. |
| `fecha_inicializacion` | `TIMESTAMP` | `LocalDateTime` | `NULL` | Se fija al salir de `PENDIENTE` por primera vez y se conserva aunque se reabra. |
| `fecha_finalizacion_esperada` | `TIMESTAMP` | `LocalDateTime` | `NULL` | Fecha límite estimada opcional. |
| `fecha_finalizacion_real` | `TIMESTAMP` | `LocalDateTime` | `NULL` | Se fija al llegar a `COMPLETADA` y se limpia a `null` si se reabre. |

### 2.8. `log_tareas` (`LogTarea.java` · `@Table(name = "log_tareas")`)
| Columna | Tipo SQL | Tipo Java (JPA) | Restricciones | Propósito |
| :--- | :--- | :--- | :--- | :--- |
| `id` | `INT AUTO_INCREMENT` | `Integer` | `PRIMARY KEY` | Identificador secuencial del evento. |
| `id_tarea` | `INT` | `Tarea` (`@ManyToOne LAZY`) | `NOT NULL, FOREIGN KEY (tareas.id)` | Tarea auditada (`CascadeType.ALL` y `orphanRemoval = true` desde `Tarea`). |
| `id_usuario` | `INT` | `Usuario` (`@ManyToOne LAZY`) | `NOT NULL, FOREIGN KEY (usuarios.id)` | Autor del evento (creación, transición, bloqueo o comentario). |
| `tipo_evento` | `VARCHAR(20)` | `TipoEventoLog` (Enum) | `NOT NULL` | `CREACION`, `TRANSICION`, `BLOQUEO`, `COMENTARIO`. |
| `estado_anterior` | `VARCHAR(25)` | `EstadoTarea` (Enum) | `NULL` | Estado previo en `TRANSICION` y `BLOQUEO`. |
| `estado_nuevo` | `VARCHAR(25)` | `EstadoTarea` (Enum) | `NULL` | Nuevo estado alcanzado. |
| `comentario` | `TEXT` | `String` | `NULL` | Motivo obligatorio en `BLOQUEO` y contenido en `COMENTARIO`. |
| `fecha_registro` | `TIMESTAMP` | `LocalDateTime` | `NOT NULL, updatable = false` | Momento exacto del registro (`@OrderBy("fechaRegistro DESC")`). |

---

## 3. Consultas Clave en Spring Data JPA

Todas las entidades mantienen relaciones `FetchType.LAZY` y se proyectan hacia registros DTO inmutables (`TareaResponse`, `LogTareaResponse`, `FaseDTO`, `MiembroEquipoDTO`) dentro de transacciones `@Transactional` para evitar `LazyInitializationException`:

| Necesidad de Negocio | Repositorio | Método en Spring Data JPA |
| :--- | :--- | :--- |
| **Normalización y control de cursos por periodo** | `CursoRepository` | `existsByNombreAndPeriodoAcademico(nombre, periodo)`<br>`findAllByNombreNormalizadoAndPeriodoAcademico(nombre, periodo)` |
| **Validar login y perfil propio** | `UsuarioRepository` | `findByCorreoIgnoreCase(correo)`<br>`existsByCorreo(correo)` |
| **Listar alumnos activos de un curso** | `UsuarioRepository` | `findAllByCurso_IdAndActivoTrue(idCurso)`<br>`findAllByCurso_Id(idCurso)` |
| **Controlar único reto activo por curso** | `RetoRepository` | `findAllByCurso_IdAndEstadoReto(idCurso, EstadoReto.ACTIVO)`<br>`existsByNombreAndCurso_Id(nombre, idCurso)` |
| **Obtener el tablero activo y membresías** | `MiembroGrupoRepository` | `findFirstByUsuario_IdAndGrupo_Reto_EstadoReto(idUsuario, EstadoReto.ACTIVO)`<br>`existsByUsuario_IdAndGrupo_Id(idUsuario, idGrupo)`<br>`existsByUsuario_IdAndGrupo_Reto_Id(idUsuario, idReto)` |
| **Listar fases ordenadas del tablero** | `FaseRepository` | `findAllByGrupo_IdOrderByOrdenAsc(idGrupo)`<br>`findByIdAndGrupo_Id(idFase, idGrupo)` |
| **Listar tareas del tablero y validar borrado de fase** | `TareaRepository` | `findAllByFase_Grupo_Id(idGrupo)`<br>`existsByFase_Id(idFase)` |
| **Purga recursiva en cierre de periodo** | `LogTareaRepository` | `findAllByTarea_Fase_Grupo_Id(idGrupo)`<br>`existsByUsuario_Id(idUsuario)` |
