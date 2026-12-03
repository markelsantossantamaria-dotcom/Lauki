# 📖 Especificación de Historias de Usuario (Product Backlog): "Mapeando el Caos" (Lauki)

> **Proyecto:** Reto 03 — Mapeando el Caos (**Lauki**)  
> **Centro:** Zabalburu Ikastetxea — 2º DAW (Metodología ETHAZI)  
> **Estándar:** Metodologías Ágiles / Product Backlog con Criterios de Aceptación BDD (*Behavior-Driven Development*)  
> **Tecnologías:** Spring Boot 3.2.4 + Spring Data JPA + Spring Security 6 + Thymeleaf (Layout Dialect) + Bootstrap 5 + JS Vanilla (`main.js`)

---

## Matriz de Cobertura: Historias de Usuario vs. Casos de Uso

| Historia de Usuario | Título | Caso de Uso Vinculado | Rol Principal |
| :---: | :--- | :---: | :---: |
| **`[US-01]`** | Autenticación Unificada y Redirección por Rol | `CU-01` | Estudiante / Administrador |
| **`[US-02]`** | Cierre de Sesión Seguro | `CU-06` | Estudiante / Administrador |
| **`[US-03]`** | Gestión de Cursos por Periodo Lectivo y Usuarios | `CU-02` | Administrador |
| **`[US-04]`** | Creación y Edición de Retos y Grupos con Fases Iniciales | `CU-02` | Administrador |
| **`[US-05]`** | Archivo, Desactivación y Eliminación Segura de Cursos y Usuarios | `CU-02` | Administrador |
| **`[US-06]`** | Autoasignación de Roles Internos ETHAZI (Etiqueta Visual) | `CU-03` | Estudiante |
| **`[US-07]`** | Estructuración, Edición y Borrado de Fases del Tablero | `CU-04` | Estudiante |
| **`[US-08]`** | Creación, Edición y Eliminación de Tareas del Tablero | `CU-05` | Estudiante |
| **`[US-09]`** | Asignación de Responsable Individual de Tarea | `CU-05` | Estudiante |
| **`[US-10]`** | Movimiento de Tarjetas Kanban y Registro Automático de Tiempos | `CU-05` | Estudiante |
| **`[US-11]`** | Bloqueo Justificado, Desbloqueo y Comentarios de Seguimiento | `CU-05` | Estudiante |
| **`[US-12]`** | Ciclo de Vida de Retos (Inicio, Finalización y Borrado) | `CU-08` | Administrador |
| **`[US-13]`** | Consulta de Proyectos Finalizados en Modo Solo Lectura | `CU-07` | Estudiante |
| **`[US-14]`** | Cierre de Periodo Académico, Promoción Automática y Purga Recursiva | `CU-09` | Administrador |
| **`[US-15]`** | Gestión de Perfil Propio (Foto de Perfil y Cambio de Contraseña) | `CU-10` | Estudiante / Administrador |
| **`[US-16]`** | Tema Claro/Oscuro, Acentos, Notificaciones Toast y Diseño Responsive | `CU-10` | Estudiante / Administrador |

---

## Bloque 1: Seguridad y Acceso Unificado

### `[US-01]` — Autenticación Unificada y Redirección por Rol
- **Enunciado:** Como usuario (Administrador o Estudiante matriculado), quiero iniciar sesión en `/login` con mi correo y contraseña para acceder directamente a mi espacio de trabajo.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Login de Administrador**
    - **Dado que** existe mi cuenta `ADMINISTRADOR` con `activo = true` y contraseña cifrada en BCrypt.
    - **Cuando** inicio sesión en `/login`.
    - **Entonces** el sistema me redirige a `/admin/panel` mostrando los contadores actuales de cursos, usuarios, retos y grupos.
  - **Escenario 2: Login de Estudiante**
    - **Dado que** existe mi cuenta `ESTUDIANTE` con `activo = true`.
    - **Cuando** inicio sesión en `/login`.
    - **Entonces** el sistema me redirige a `/estudiante/inicio`.
  - **Escenario 3: Credenciales erróneas o usuario inactivo**
    - **Dado que** introduzco credenciales inválidas o mi cuenta tiene `activo = false`.
    - **Cuando** intento iniciar sesión.
    - **Entonces** el acceso es denegado y se muestra *"Credenciales incorrectas o cuenta desactivada"*.

### `[US-02]` — Cierre de Sesión Seguro
- **Enunciado:** Como usuario autenticado, quiero cerrar mi sesión en cualquier momento para proteger mi cuenta en equipos compartidos.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Desconexión limpia**
    - **Dado que** tengo una sesión activa.
    - **Cuando** envío `POST /logout` desde el menú de usuario.
    - **Entonces** se invalida la sesión HTTP, se borra `JSESSIONID` y se redirige a `/login?logout`.

---

## Bloque 2: Administración Multi-Curso, Retos y Promoción

### `[US-03]` — Gestión de Cursos por Periodo Lectivo y Usuarios
- **Enunciado:** Como Administrador, quiero gestionar cursos con su periodo académico en `/admin/cursos` y matricular estudiantes o crear docentes en `/admin/usuarios` para reutilizar la plataforma cada año escolar.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Alta de curso normalizado y validado**
    - **Dado que** introduzco un curso como `1 daw` y un periodo consecutivo válido `YYYY/YYYY` no anterior al año actual.
    - **Cuando** guardo el formulario.
    - **Entonces** el sistema normaliza el nombre a `1º DAW`, impide duplicados para el mismo `(nombre, periodo_academico)` y ordena los cursos activos/inactivos automáticamente.
  - **Escenario 2: Alta y edición de usuarios con validación**
    - **Dado que** gestiono las pestañas *Estudiantes* o *Administradores* en `/admin/usuarios`.
    - **Cuando** creo o edito un usuario.
    - **Entonces** el sistema valida formato de correo y longitud mínima de contraseña (5 caracteres), cifra la contraseña con BCrypt y conserva la pestaña activa tras recargar.

### `[US-04]` — Creación y Edición de Retos y Grupos con Fases Iniciales
- **Enunciado:** Como Administrador, quiero crear/editar retos en `/admin/retos` y gestionar equipos en `/admin/grupos` para que cada equipo disponga inmediatamente de su tablero Kanban.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Alta de reto con control de reto activo único**
    - **Dado que** un curso ya tiene un reto en estado `ACTIVO`.
    - **Cuando** creo un nuevo reto para ese mismo curso.
    - **Entonces** el nuevo reto se guarda automáticamente como `INACTIVO`.
  - **Escenario 2: Creación y edición de grupos sin duplicados**
    - **Dado que** creo o edito un grupo vinculado a un reto.
    - **Cuando** guardo el grupo.
    - **Entonces** se impide duplicar nombre dentro del mismo reto (case-insensitive), se generan automáticamente las 3 fases base (*Análisis y Diseño*, *Desarrollo*, *Pruebas y Despliegue*) y se ordenan las tarjetas en orden numérico descendente de reto.

### `[US-05]` — Archivo, Desactivación y Eliminación Segura de Cursos y Usuarios
- **Enunciado:** Como Administrador, quiero poder archivar cursos/usuarios o eliminar registros creados por error sin comprometer datos con actividad.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Eliminación de curso con doble confirmación**
    - **Dado que** solicito eliminar un curso en `/admin/cursos`.
    - **Cuando** confirmo ambos pasos del modal.
    - **Entonces** el sistema elimina el curso solo si no tiene alumnos ni retos dependientes; en caso contrario bloquea la eliminación y recomienda desactivarlo.

---

## Bloque 3: Organización Interna del Equipo

### `[US-06]` — Autoasignación de Roles Internos ETHAZI (Etiqueta Visual)
- **Enunciado:** Como Estudiante, quiero elegir mi rol organizativo dentro de mi equipo (`GESTOR`, `ANALISTA`, `DESARROLLADOR`, `COLABORADOR`) desde `/estudiante/equipo`.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Cambio de rol en línea**
    - **Dado que** pertenezco a un grupo con reto `ACTIVO`.
    - **Cuando** actualizo el rol de un miembro y guardo.
    - **Entonces** se persiste `miembros_grupos.rol_en_grupo` y se refresca la insignia del equipo.

### `[US-07]` — Estructuración, Edición y Borrado de Fases del Tablero
- **Enunciado:** Como Estudiante, quiero añadir, editar o eliminar fases vacías en `/estudiante/fases` para adaptar el tablero al plan de trabajo del equipo.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Alta y edición sin duplicados**
    - **Dado que** mi grupo tiene un reto `ACTIVO`.
    - **Cuando** creo o edito una fase con nombre único y orden `>= 1`.
    - **Entonces** la fase se actualiza y aparece en el filtro del tablero Kanban.
  - **Escenario 2: Bloqueo de eliminación con tareas**
    - **Dado que** una fase contiene al menos una tarea (`existsByFase_Id`).
    - **Cuando** intento eliminarla.
    - **Entonces** el sistema impide el borrado e informa de la restricción.

---

## Bloque 4: Core Kanban, Auditoría e Historial

### `[US-08]` — Creación, Edición y Eliminación de Tareas del Tablero
- **Enunciado:** Como Estudiante, quiero crear, editar y eliminar tareas en `/estudiante/tablero` manteniendo la trazabilidad en `log_tareas`.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Alta de tarea**
    - **Dado que** envío el formulario de nueva tarea en un reto `ACTIVO`.
    - **Cuando** se persiste la tarea.
    - **Entonces** nace en estado `PENDIENTE` con un evento `CREACION` en `log_tareas`.
  - **Escenario 2: Eliminación en cascada**
    - **Dado que** elimino una tarea de mi grupo activo.
    - **Cuando** se confirma el borrado.
    - **Entonces** se eliminan la tarea y todos sus logs asociados sin errores de integridad.

### `[US-09]` — Asignación de Responsable Individual de Tarea
- **Enunciado:** Como Estudiante, quiero asignar un único miembro activo de mi grupo como titular de cada tarea.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Validación de pertenencia**
    - **Dado que** intento asignar un usuario a una tarea.
    - **Cuando** el usuario pertenece al mismo grupo y está activo.
    - **Entonces** se guarda como `id_asignado`; si pertenece a otro grupo o está inactivo, se rechaza la operación.

### `[US-10]` — Movimiento de Tarjetas Kanban y Registro Automático de Tiempos
- **Enunciado:** Como Estudiante, quiero arrastrar tareas entre columnas vía `POST /estudiante/tareas/{id}/mover` para reflejar el avance real del proyecto.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Transición válida con captura de tiempos**
    - **Dado que** la tarea tiene responsable asignado.
    - **Cuando** la muevo a `EN_PROGRESO`, `EN_SUPERVISION` o `COMPLETADA`.
    - **Entonces** se fija `fecha_inicializacion` (si era nula), se fija `fecha_finalizacion_real` al completar (o se limpia al reabrir) y se registra un evento `TRANSICION`.
  - **Escenario 2: Rechazo sin responsable**
    - **Dado que** una tarea carece de responsable.
    - **Cuando** intento moverla.
    - **Entonces** el endpoint devuelve HTTP `400` (`ErrorResponse`), la tarjeta se rechaza visualmente y se muestra un toast de aviso.

### `[US-11]` — Bloqueo Justificado, Desbloqueo y Comentarios de Seguimiento
- **Enunciado:** Como Estudiante, quiero registrar obligatoriamente el motivo de un bloqueo y publicar comentarios técnicos en las tarjetas.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Bloqueo atómico con motivo**
    - **Dado que** arrastro una tarea con responsable a `BLOQUEADA`.
    - **Cuando** completo el motivo en el modal obligatorio y envío el formulario.
    - **Entonces** la tarea pasa a `BLOQUEADA` y se crea un registro `BLOQUEO` con el motivo en `log_tareas`.
  - **Escenario 2: Comentarios de seguimiento**
    - **Dado que** añado un comentario no vacío desde la tarjeta.
    - **Cuando** lo guardo.
    - **Entonces** se añade un evento `COMENTARIO` visible en la cronología de la tarea.

### `[US-12]` — Ciclo de Vida de Retos (Inicio, Finalización y Borrado)
- **Enunciado:** Como Administrador, quiero iniciar retos `INACTIVO`, finalizar retos `ACTIVO` y eliminar retos sin grupos desde `/admin/retos` con doble confirmación.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Bloqueo de inicio si existe otro reto activo**
    - **Dado que** el curso ya tiene un reto `ACTIVO`.
    - **Cuando** intento iniciar otro reto `INACTIVO` del mismo curso.
    - **Entonces** se lanza `RetoActivoExistenteEnCursoException`, el reto permanece `INACTIVO` y se muestra un toast de error.
  - **Escenario 2: Finalización y preservación histórica**
    - **Dado que** confirmo los dos pasos del modal de *Finalizar Reto*.
    - **Cuando** se procesa `POST /admin/retos/{id}/finalizar`.
    - **Entonces** el reto pasa a `FINALIZADO` y todos sus grupos quedan cerrados en solo lectura.

### `[US-13]` — Consulta de Proyectos Finalizados en Modo Solo Lectura
- **Enunciado:** Como Estudiante, quiero consultar en `/estudiante/historial` los tableros de retos finalizados en los que participé.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Lectura inmutable**
    - **Dado que** formé parte de un grupo cuyo reto está `FINALIZADO`.
    - **Cuando** abro `/estudiante/historial/{idGrupo}`.
    - **Entonces** visualizo el tablero completo en modo solo lectura sin posibilidad de edición ni arrastre.

---

## Bloque 5: Cierre de Periodo, Perfil Propio y Experiencia de Usuario

### `[US-14]` — Cierre de Periodo Académico, Promoción Automática y Purga Recursiva
- **Enunciado:** Como Administrador, quiero cerrar un periodo académico en `/admin/promocion` promocionando cursos de 1º o finalizando cursos de 2º con purga recursiva controlada.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Cierre de curso de 1º**
    - **Dado que** selecciono un curso de 1º (ej. `1º ASIR · 2026/2027`) y asigno `Promocionar a segundo`, `Repetidor`, `Cambio de ciclo formativo` o `Baja académica` a cada alumno.
    - **Cuando** confirmo ambos pasos del modal irreversible.
    - **Entonces** el sistema crea automáticamente `2º ASIR (2027/2028)` si no existía, asigna a los promocionados, desasigna el curso a repetidores y cambios de ciclo (manteniéndolos activos) y desasigna y marca inactivos a las bajas académicas.
  - **Escenario 2: Cierre de curso terminal de 2º y purga recursiva**
    - **Dado que** selecciono un curso de 2º y marco alumnos como `Fin de ciclo formativo`.
    - **Cuando** ejecuto el cierre.
    - **Entonces** el sistema purga recursivamente los grupos, fases, tareas, logs, retos y egresados sin dependencias activas; si un egresado comparte historial con un repetidor, queda inactivo (`activo = false`) y se purga automáticamente cuando dicho repetidor finalice el ciclo.

### `[US-15]` — Gestión de Perfil Propio (Foto de Perfil y Cambio de Contraseña)
- **Enunciado:** Como usuario autenticado, quiero cambiar mi contraseña y subir o eliminar mi foto de perfil sin intervención del administrador.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Cambio de contraseña con validación**
    - **Dado que** abro *Cambiar contraseña* desde el menú de usuario.
    - **Cuando** introduzco mi contraseña actual correcta y una nueva válida (≥ 6 caracteres, diferente a la actual).
    - **Entonces** se actualiza el hash BCrypt y recibo confirmación toast sin recargar la página.
  - **Escenario 2: Subida y borrado de foto de perfil**
    - **Dado que** subo una imagen JPG, PNG o WEBP de hasta 2 MB.
    - **Cuando** el backend verifica su firma binaria y la guarda en `usuarios`.
    - **Entonces** se actualizan al instante todos los avatares de mi usuario en la vista actual; al eliminarla, se restauran las iniciales.

### `[US-16]` — Tema Claro/Oscuro, Acentos, Notificaciones Toast y Diseño Responsive
- **Enunciado:** Como usuario, quiero alternar entre modo claro y oscuro, elegir color de acento y operar cómodamente desde escritorio, tablet o móvil.
- **Criterios de Aceptación (BDD):**
  - **Escenario 1: Persistencia visual y accesibilidad**
    - **Dado que** cambio tema (`light`/`dark`), acento (`magenta`/`cyan`) o estado del sidebar.
    - **Cuando** navego por cualquier vista de administrador o estudiante.
    - **Entonces** las preferencias se mantienen en `localStorage`, todos los formularios/modales/selectores personalizados conservan contraste legible y las notificaciones se muestran mediante toasts unificados.
