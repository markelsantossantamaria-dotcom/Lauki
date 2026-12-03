# 📋 Especificación de Casos de Uso del Sistema: "Mapeando el Caos" (Lauki)

> **Proyecto:** Reto 03 — Mapeando el Caos (**Lauki**)  
> **Centro:** Zabalburu Ikastetxea — 2º DAW (Metodología ETHAZI)  
> **Estándar:** IEEE 830 / Especificación de Casos de Uso  
> **Tecnologías:** Spring Boot 3.2.4 (Spring MVC + REST) + Spring Data JPA (Hibernate 6) + Spring Security 6 + Thymeleaf (Layout Dialect) + Bootstrap 5 + JS Vanilla (`main.js`)

---

## Índice de Casos de Uso

| Código | Nombre del Caso de Uso | Actores Principales | Módulo del Sistema |
| :---: | :--- | :--- | :--- |
| **CU-01** | Autenticación Unificada y Redirección por Rol | Estudiante, Administrador | Seguridad / Sesión |
| **CU-02** | Gestión Académica Multi-Curso (Cursos, Usuarios, Retos y Grupos) | Administrador | Administración Global |
| **CU-03** | Asignación de Roles Internos ETHAZI (Informativo) | Estudiante | Gestión de Equipos |
| **CU-04** | Estructuración y Edición de Fases del Tablero | Estudiante | Planificación de Reto |
| **CU-05** | Ciclo de Vida Kanban y Auditoría de Tareas | Estudiante | Core Kanban |
| **CU-06** | Cierre de Sesión Seguro | Estudiante, Administrador | Seguridad / Sesión |
| **CU-07** | Consulta de Historial de Retos Finalizados (Solo Lectura) | Estudiante | Histórico / Trazabilidad |
| **CU-08** | Ciclo de Vida de Retos (Inicio, Finalización y Borrado) | Administrador | Administración Global / Histórico |
| **CU-09** | Cierre de Periodo Académico, Promoción Masiva y Purga Recursiva | Administrador | Gestión Académica Anual |
| **CU-10** | Gestión de Perfil Propio y Preferencias de Interfaz | Estudiante, Administrador | Perfil y Experiencia de Usuario |

---

## CU-01: Autenticación Unificada y Redirección por Rol

### Descripción
Permite tanto a los Administradores como a los Estudiantes iniciar sesión desde la pantalla única (`/login`) y redirigir automáticamente a cada perfil hacia su espacio de trabajo.

### Precondiciones
1. Al arrancar, `DataInitializer.java` cifra automáticamente cualquier contraseña pendiente a BCrypt, normaliza los nombres de cursos al formato `Xº XXXX` y asegura las cuentas iniciales por defecto si la tabla está vacía.
2. El usuario tiene `activo = true` en `usuarios`.

### Flujo Principal
1. El usuario introduce `correo` y `contrasena` en `/login`.
2. Spring Security valida las credenciales contra `usuarios` (con `BCryptPasswordEncoder` y comprobación `activo == true`).
3. El manejador de autenticación redirige según rol:
   - **`ADMINISTRADOR`** → `/admin/panel` (dashboard con contadores dinámicos de cursos, usuarios, retos y grupos).
   - **`ESTUDIANTE`** → `/estudiante/inicio` (acceso directo a Mi Tablero, Mi Equipo, Fases e Historial).

### Flujos Alternativos
- **2a. Credenciales incorrectas o cuenta desactivada:** Redirige a `/login?error` mostrando *"Credenciales incorrectas o cuenta desactivada"*.

---

## CU-02: Gestión Académica Multi-Curso (Cursos, Usuarios, Retos y Grupos)

### Descripción
El Administrador gestiona de forma integral los cursos por periodo lectivo, las cuentas de alumnos y docentes, los retos colaborativos y la conformación de equipos desde `/admin/**`. Todas las operaciones devuelven feedback mediante notificaciones toast flotantes unificadas.

### Flujo Principal
1. **Cursos (`/admin/cursos`):**
   - Alta y edición con normalización automática de nombre (`Xº XXXX` en mayúsculas) y validación de `periodo_academico` (`YYYY/YYYY` con años consecutivos, rango realista y no anterior al año actual en el alta).
   - Listado separado por pestañas persistentes (*Activos* / *Inactivos*) y ordenación inteligente por nombre normalizado y periodo descendente.
   - Eliminación física con modal de doble confirmación en 2 pasos (bloqueada si el curso tiene alumnos o retos asociados).
2. **Usuarios (`/admin/usuarios`):**
   - Gestión separada por pestañas persistentes (*Estudiantes* / *Administradores*), búsqueda instantánea y tabla adaptable responsive.
   - Alta, edición y eliminación validando formato de correo y longitud mínima de contraseña (5 caracteres), con cifrado BCrypt automático y desactivación (`activo = false`).
3. **Retos (`/admin/retos`):**
   - Vista en acordeones por curso (con estado abierto y scroll persistidos en sesión) y ordenación numérica natural descendente (`Reto 10 → 04 → 03 → 02 → 01`).
   - Alta y edición de retos. Si el curso ya tiene un reto `ACTIVO`, el nuevo reto se crea automáticamente en estado `INACTIVO`.
4. **Grupos (`/admin/grupos`):**
   - Tarjetas agrupadas por curso y ordenadas de mayor a menor número de reto.
   - Alta de grupo generando automáticamente **3 fases base** (*Análisis y Diseño*, *Desarrollo*, *Pruebas y Despliegue*), edición de nombre/reto (bloqueando duplicados por reto sin distinguir mayúsculas) y asignación/retirada de alumnos del mismo curso.

### Flujos Alternativos
- **1a / 2a / 3a / 4a. Duplicados o dependencias:** El servicio lanza excepciones de negocio controladas (`ReglaNegocioException`, `RecursoDuplicadoException`, `FormatoPeriodoInvalidoException`, `UsuarioFueraDelCursoException`, `UsuarioYaAsignadoAlRetoException`) mostradas como toast de error sin interrumpir el flujo.

---

## CU-03: Asignación de Roles Internos ETHAZI (Informativo)

### Descripción
Los integrantes de un grupo con reto activo seleccionan su rol organizativo (`GESTOR`, `ANALISTA`, `DESARROLLADOR` o `COLABORADOR`) como etiqueta visual de seguimiento pedagógico.

### Flujo Principal
1. El Estudiante accede a `/estudiante/equipo` (o `/grupo/equipo`).
2. Pulsa editar sobre un miembro, selecciona el nuevo rol en línea y envía `POST /estudiante/equipo/rol`.
3. `EquipoFaseService.asignarRol` actualiza `miembros_grupos.rol_en_grupo` y recarga la vista.

---

## CU-04: Estructuración y Edición de Fases del Tablero

### Descripción
Permite a los miembros de un grupo con reto activo crear fases adicionales, editar su nombre/orden o eliminar fases que no contengan tareas.

### Flujo Principal
1. El Estudiante accede a `/estudiante/fases` (o `/grupo/fases`), donde se muestran las fases ordenadas ascendentemente junto a su contador de tareas.
2. Puede crear (`POST /estudiante/fases/crear`), editar (`POST /estudiante/fases/editar`) o eliminar (`POST /estudiante/fases/eliminar`).

### Flujos Alternativos
- **2a. Nombre duplicado:** Se rechaza si ya existe otra fase con el mismo nombre en el grupo (case-insensitive).
- **2b. Fase con tareas:** Si `tareaRepository.existsByFase_Id` es verdadero, se muestra el modal/aviso impidiendo la eliminación.

---

## CU-05: Ciclo de Vida Kanban y Auditoría de Tareas

### Descripción
Gestiona el tablero Kanban interactivo de 5 columnas (`PENDIENTE`, `EN_PROGRESO`, `BLOQUEADA`, `EN_SUPERVISION`, `COMPLETADA`), el filtrado por fase, la titularidad individual y la auditoría inmutable en `log_tareas`.

### Precondiciones
1. El usuario pertenece al `grupo` en `miembros_grupos` y su `reto` está `ACTIVO`.

### Subflujos Operativos
- **A. Creación (`POST /estudiante/tareas/crear`):** Crea la tarea en `PENDIENTE` y registra el evento `CREACION` en `log_tareas`.
- **B. Edición y Descripción (`POST /estudiante/tareas/editar`, `POST /estudiante/tareas/descripcion`):** Actualiza título, fase, responsable (perteneciente al mismo grupo y activo) o descripción.
- **C. Movimiento Drag & Drop (`POST /estudiante/tareas/{id}/mover` · API REST JSON):**
  - Exige responsable asignado; si no existe, `GlobalExceptionHandler` responde HTTP `400` con `ErrorResponse` y la tarjeta se rechaza visualmente con un toast.
  - Fija `fecha_inicializacion` al salir por primera vez de `PENDIENTE`.
  - Fija `fecha_finalizacion_real` al llegar a `COMPLETADA` y la limpia si se reabre.
  - Registra un evento `TRANSICION` en `log_tareas`.
- **D. Bloqueo Justificado (`POST /estudiante/tareas/bloquear`):** Exige motivo no vacío en modal obligatorio; actualiza a `BLOQUEADA` y guarda un evento `BLOQUEO` con el motivo en `log_tareas`.
- **E. Comentarios (`POST /estudiante/tareas/comentar`):** Añade un evento `COMENTARIO` visible en la cronología de la tarjeta.
- **F. Eliminación (`POST /estudiante/tareas/eliminar`):** Elimina la tarea junto con sus logs en cascada (`CascadeType.ALL`, `orphanRemoval = true`).

---

## CU-06: Cierre de Sesión Seguro

### Flujo Principal
1. El usuario pulsa **Cerrar sesión** (`POST /logout`).
2. Spring Security invalida la sesión HTTP, borra la cookie `JSESSIONID` y redirige a `/login?logout`.

---

## CU-07: Consulta de Historial de Retos Finalizados (Solo Lectura)

### Flujo Principal
1. El Estudiante accede a `/estudiante/historial` (o `/grupo/historial`).
2. El sistema lista los grupos donde participó cuyo reto está en estado `FINALIZADO`.
3. Al abrir un detalle (`/estudiante/historial/{idGrupo}`), `EquipoFaseService.cargarHistorial` verifica pertenencia previa y renderiza las columnas en modo inmutable (`soloLectura = true`).

---

## CU-08: Ciclo de Vida de Retos (Inicio, Finalización y Borrado)

### Descripción
Permite al Administrador controlar el estado de cada reto en `/admin/retos` garantizando que nunca haya más de un reto `ACTIVO` simultáneamente por curso.

### Flujo Principal
1. **Iniciar Reto (`POST /admin/retos/{id}/activar`):** Disponible en retos `INACTIVO` con modal de doble confirmación en 2 pasos. Si el curso ya tiene un reto en curso, `AdminGrupoRetoService.activarReto` lanza `RetoActivoExistenteEnCursoException` y bloquea el inicio.
2. **Finalizar Reto (`POST /admin/retos/{id}/finalizar`):** Disponible en retos `ACTIVO` con modal de doble confirmación en 2 pasos. Transiciona el reto a `FINALIZADO`, congelando sus grupos como historial de solo lectura.
3. **Eliminar Reto (`POST /admin/retos/eliminar`):** Doble confirmación en 2 pasos; se bloquea si el reto ya tiene grupos asociados.

---

## CU-09: Cierre de Periodo Académico, Promoción Masiva y Purga Recursiva

### Descripción
Permite al Administrador procesar el fin de curso de una promoción completa en `/admin/promocion` dentro de una transacción atómica (`PromocionPeriodoService.ejecutarCierrePeriodo`).

### Flujo Principal
1. El Administrador selecciona el curso origen en `/admin/promocion`. El sistema detecta automáticamente si es un curso de **1º** (promoción) o un curso terminal de **2º** (fin de ciclo).
2. Para cada estudiante matriculado elige una de las 4 acciones disponibles, visualizando su resultado en un cuadro informativo no editable:
   - **En cursos de 1º:**
     1. `PROMOCIONAR` (*Promocionar a segundo*): asigna al alumno al curso superior `2º XXXX` del periodo siguiente, creándolo automáticamente si no existía.
     2. `REPETIR` (*Repetidor*): desasigna el curso (`curso = null`) manteniendo al alumno activo.
     3. `CAMBIO_CICLO` (*Cambio de ciclo formativo*): desasigna el curso (`curso = null`) manteniendo al alumno activo.
     4. `BAJA_ACADEMICA` (*Baja académica*): desasigna el curso y marca al alumno como inactivo (`activo = false`).
   - **En cursos de 2º (terminales):**
     1. `FIN_CICLO` (*Fin de ciclo formativo*): purga recursivamente los grupos, fases, tareas, logs, retos vacíos y usuarios egresados cuyo historial ya no necesita ningún alumno activo; si comparten grupo con un repetidor, pasan a `activo = false` y `curso = null` hasta que dicho repetidor egrese.
     2. `REPETIR`, `CAMBIO_CICLO` y `BAJA_ACADEMICA` con el mismo comportamiento anterior.
3. Al pulsar **Revisar y Ejecutar Cierre**, se abre el modal resumen en 2 pasos:
   - **Paso 1:** Balance numérico de la operación (incluyendo el aviso amarillo de purga únicamente en cierre de 2º).
   - **Paso 2:** Confirmación definitiva mediante checkbox advirtiendo que los cambios no son reversibles.
4. Al confirmar (`POST /admin/promocion/ejecutar`), el sistema procesa el cierre y muestra el resumen completo en un toast.

---

## CU-10: Gestión de Perfil Propio y Preferencias de Interfaz

### Descripción
Cualquier usuario autenticado (`ADMINISTRADOR` o `ESTUDIANTE`) puede gestionar sus credenciales, su foto de perfil y la apariencia de la aplicación desde `layout.html`.

### Subflujos Operativos
- **A. Cambio de contraseña (`POST /perfil/cambiar-contrasena`):** Petición AJAX JSON que valida la contraseña actual con BCrypt, exige mínimo 6 caracteres, coincidencia de confirmación y que la nueva sea distinta a la actual.
- **B. Foto de perfil (`POST /perfil/foto`, `POST /perfil/foto/eliminar`, `GET /usuarios/{id}/foto`):** Acepta únicamente JPG, PNG o WEBP (≤ 2 MB) verificando la cabecera binaria real del archivo, actualiza los avatares en la página sin recargar y permite eliminarla volviendo a las iniciales.
- **C. Preferencias UI:** Alternancia de modo claro/oscuro (`data-theme`), color de acento (`magenta`/`cyan`) y sidebar colapsable persistidos en `localStorage`.
