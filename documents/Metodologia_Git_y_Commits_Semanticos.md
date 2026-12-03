# 🐙 Metodología de Control de Versiones (Git), Commits Semánticos y Flujo de Trabajo (Lauki)

> **Proyecto:** Reto 03 — Mapeando el Caos (**Lauki**)  
> **Centro:** Zabalburu Ikastetxea — 2º DAW (Metodología ETHAZI)  
> **Versión de Referencia:** Release **v1.0** (8 Tablas, Panel Admin Completo, Cierre de Periodo, Perfil Multimedia, Kanban, Suite QA y CI/CD Docker)  
> **Requisito Cubierto:** **R6 — Calidad y Mantenibilidad** (Control de versiones colaborativo, trazabilidad por Historia de Usuario, testing e integración continua en AlmaLinux)  
> **Estándar Aplicado:** *GitFlow Ligero* + *Conventional Commits 1.0*  
> **Documentos Relacionados:** [Especificación Historias de Usuario](Especificacion_Historias_de_Usuario.md) · [Casos de Uso](Especificacion_Casos_de_Uso.md) · [Modelo de Base de Datos](Modelo_de_Base_de_Datos.md)

---

## 1. Estrategia de Ramas (GitFlow Ligero para 4 Integrantes)

Para optimizar el flujo de trabajo del equipo sin bloqueos ni conflictos complejos, el repositorio de **Lauki** emplea un modelo de **3 niveles de ramas**:

1. **`main` (Producción / Entrega ASIR & CI/CD):**
   - Contiene exclusivamente versiones 100% estables, probadas y preparadas para desplegarse con `docker-compose.prod.yml`.
   - Cada push a `main` dispara automáticamente el workflow de GitHub Actions (`.github/workflows/deploy.yml`) sobre el runner *self-hosted* de AlmaLinux.
   - **Regla estricta:** No se realizan commits directos sobre `main`; únicamente recibe fusiones desde `develop`.
2. **`develop` (Integración Diaria del Equipo):**
   - Rama base donde confluye el trabajo de los integrantes.
   - Todo código integrado en `develop` debe compilar (`./mvnw clean compile`) y superar las pruebas (`./mvnw test`).
3. **Ramas de Funcionalidad / Corrección (`feat/...`, `fix/...`, `test/...`, `docs/...`, `feature-<nombre>`):**
   - Ramas creadas desde `develop` para implementar Historias de Usuario (`US-01` a `US-16`), correcciones o suites de pruebas.

```mermaid
flowchart LR
    subgraph Estable["Rama de Entrega (main · CI/CD AlmaLinux)"]
        M1["v0.1 - Base Dominio (8 Tablas)"] --> M2["v0.2 - Admin y Equipo (Beta ASIR)"] --> M3["v1.0 - Release Completa + Promoción + CI/CD"]
    end

    subgraph Integracion["Rama de Integración Diaria (develop)"]
        D1["Fase 1: Dominio y Auth"] --> D2["Fase 2: Admin Multi-Curso"] --> D3["Fase 3: Equipo y Fases"] --> D4["Fase 4: Kanban, Perfil y Promoción"] --> D5["Fase 5: QA, UI y Docker"]
    end

    M1 --> D1
    D2 -->|"Entrega Beta ASIR"| M2
    D5 -->|"Release v1.0"| M3
```

---

## 2. Estándar de Commits Semánticos (Conventional Commits 1.0)

### 2.1. Estructura del Mensaje de Commit

```text
<tipo>(<alcance>): <descripción breve en imperativo sin punto final> [US-XX]
```

- **Regla 1 (Imperativo presente):** *"añadir"*, *"corregir"*, *"validar"*, *"refactorizar"* (evitar pasado o gerundio).
- **Regla 2 (Concisión):** La primera línea no debe superar los **72 caracteres**.
- **Regla 3 (Trazabilidad):** Vincular `[US-XX]` cuando el cambio corresponda a una Historia de Usuario concreta.

### 2.2. Catálogo de Tipos (`<tipo>`) Permitidos

| Tipo | Significado Técnico | Ejemplo de Uso en Lauki |
| :---: | :--- | :--- |
| **`feat`** | Incorpora una nueva funcionalidad o vista de usuario. | `feat(admin): implementar cierre de periodo y purga recursiva [US-14]` |
| **`fix`** | Corrige un error de programación, validación o consulta JPA. | `fix(fases): impedir borrado de fase si contiene tareas [US-07]` |
| **`refactor`** | Reestructura código existente sin alterar su comportamiento funcional. | `refactor(ui): centralizar scripts de vistas admin en main.js` |
| **`style`** | Ajustes visuales de interfaz (CSS, modo oscuro, responsive) sin cambio lógico. | `style(ui): corregir contraste en modo oscuro y tabla responsive [US-16]` |
| **`test`** | Incorpora o corrige pruebas unitarias o slice (`R6`). | `test(admin): añadir tests unitarios y WebMvcTest de controladores` |
| **`docs`** | Documentación técnica en Markdown o diagramas Mermaid. | `docs(bdd): actualizar modelo ER con periodo academico y foto perfil` |
| **`chore`** | Configuración de compilación (`pom.xml`, `.gitignore`, Docker, CI/CD). | `chore(docker): ajustar configuracion de produccion y dockerignore` |

### 2.3. Catálogo de Alcances (`<alcance>`) Oficiales de Lauki

| Alcance | Paquete o Carpeta Afectada |
| :---: | :--- |
| **`(domain)`** | `org.zabalburu.lauki.domain` (8 Entidades JPA y 5 Enums) |
| **`(repo)`** | `org.zabalburu.lauki.repository` (8 Interfaces `JpaRepository<Entidad, Integer>`) |
| **`(auth)`** | `SecurityConfig`, `DataInitializer`, `AuthController`, `login.html` |
| **`(admin)`** | `AdminCursoUsuarioService`, `AdminGrupoRetoService`, `PromocionPeriodoService`, `AdminController`, `templates/admin/` |
| **`(perfil)`** | `PerfilController`, `UsuarioActualAdvice`, foto de perfil y cambio de contraseña propia |
| **`(equipo)`** | `EquipoFaseService` (rol ETHAZI), `GrupoFaseController`, `estudiante/equipo.html` |
| **`(fases)`** | `EquipoFaseService` (gestión de fases), `estudiante/fases.html` |
| **`(historial)`** | Consulta de retos `FINALIZADO` en modo solo lectura (`estudiante/historial*.html`) |
| **`(kanban)`** | `KanbanTareaService`, `TableroController`, `TareaApiController`, `GlobalExceptionHandler` |
| **`(dto)`** | `org.zabalburu.lauki.dto` y `org.zabalburu.lauki.mapper` |
| **`(ui)`** | `templates/layout.html`, `static/css/styles.css`, `static/js/main.js` |
| **`(docker)`** | `Dockerfile`, `docker-compose.prod.yml`, `.dockerignore`, `.env.example`, `.github/workflows/deploy.yml` |

---

## 3. Fases de Desarrollo Completadas

| Fase | Nombre del Hito | Entregables Consolidados |
| :---: | :--- | :--- |
| **Fase 1** | **Cimientos, Dominio (8 Tablas) y Seguridad** | Entidades JPA en `org.zabalburu.lauki.domain`, repositorios, `SecurityConfig` RBAC, `DataInitializer` (cifrado BCrypt automático y normalización) y `/login`. |
| **Fase 2** | **Panel Admin Multi-Periodo, Retos y Grupos** | Gestión completa de cursos (`Xº XXXX` + `periodo_academico`), usuarios, retos (`INACTIVO`/`ACTIVO`/`FINALIZADO`, regla de único reto activo por curso) y grupos con 3 fases automáticas. |
| **Fase 3** | **Equipo ETHAZI, Fases y Tablero Kanban SSR** | Gestión de roles ETHAZI, alta/edición/borrado de fases, tablero Kanban de 5 columnas y formularios de tareas. |
| **Fase 4** | **Interactividad JS, Bloqueos, Perfil y Cierre de Periodo** | Drag & Drop con `POST /estudiante/tareas/{id}/mover`, bloqueo justificado, comentarios, historial solo lectura, foto de perfil + cambio de clave, promoción masiva con purga recursiva y centralización en `main.js`. |
| **Fase 5** | **Suite QA, Pulido UI y CI/CD Docker** | Tests unitarios (`KanbanTareaServiceTest`, `PromocionPeriodoServiceTest`, `AdminCursoUsuarioServiceTest`, `AdminCursoUsuarioOrdenEliminacionTest`, `AdminGrupoRetoServiceTest`, `AdminGrupoRetoServiceRetosTest`, `EquipoFaseServiceTest`) y tests slice `@WebMvcTest` (`AdminControllerTest`, `TableroControllerTest`, `PerfilControllerTest`), modo oscuro/responsive y despliegue automatizado en AlmaLinux. |

---

## 4. Checklist de Pull Request (Definition of Done)

Antes de fusionar hacia `develop` o `main`, verificar:

- [ ] **Compilación y Pruebas:** `./mvnw test` finaliza en `BUILD SUCCESS` sin errores.
- [ ] **Persistencia Segura:** Las consultas con relaciones `FetchType.LAZY` se proyectan a DTOs dentro de métodos `@Transactional`, evitando `LazyInitializationException`.
- [ ] **Vistas Limpias y Accesibles:** Sin bloques `<script>` ni eventos JS inline en vistas admin (lógica centralizada en `main.js`) y contraste verificado en modo claro y oscuro.
- [ ] **Secretos y Entorno:** `.env`, `target/` y configuraciones locales excluidos en `.gitignore` y `.dockerignore`; `application.yml`, `application-dev.yml` y `application-prod.yml` parametrizados por variables de entorno.
- [ ] **Commits Semánticos:** Historial limpio siguiendo `<tipo>(<alcance>): <descripción>`.

---

## 5. Chuleta de Emergencia Git

| Situación | Comando |
| :--- | :--- |
| **Corregir mensaje del último commit local** | `git commit --amend -m "feat(admin): mensaje corregido [US-03]"` |
| **Mover cambios locales (incluidos archivos nuevos) a otra rama** | `git stash push -u` → `git switch rama-destino` → `git stash pop` |
| **Resolver conflicto priorizando tu rama actual (`develop`)** | `git checkout --ours ruta/Archivo.java && git add ruta/Archivo.java` |
| **Deshacer el último commit conservando los cambios en disco** | `git reset --soft HEAD~1` |
| **Descartar cambios no commiteados de un archivo** | `git restore ruta/al/Archivo.java` |
| **Eliminar un archivo accidental del staging cuyo nombre empieza por `-`** | `git rm -f -- --nombre-raro` |
