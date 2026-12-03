package org.zabalburu.lauki.controller;

import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Fase;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.EstadoTarea;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.domain.enums.TipoEventoLog;
import org.zabalburu.lauki.dto.AlumnoPromocionItemDTO;
import org.zabalburu.lauki.dto.ResultadoCierrePeriodoDTO;
import org.zabalburu.lauki.dto.request.CrearUsuarioRequest;
import org.zabalburu.lauki.dto.response.LogTareaResponse;
import org.zabalburu.lauki.dto.response.TareaResponse;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.service.AdminCursoUsuarioService;
import org.zabalburu.lauki.service.AdminGrupoRetoService;
import org.zabalburu.lauki.service.PromocionPeriodoService;

@Controller
public class AdminController {

	private final AdminCursoUsuarioService adminCursoUsuarioService;
	private final AdminGrupoRetoService adminGrupoRetoService;
	private final PromocionPeriodoService promocionPeriodoService;
	
	@Autowired
	public AdminController(
			AdminCursoUsuarioService adminCursoUsuarioService,
			AdminGrupoRetoService adminGrupoRetoService,
			PromocionPeriodoService promocionPeriodoService) {
		this.adminCursoUsuarioService = adminCursoUsuarioService;
		this.adminGrupoRetoService = adminGrupoRetoService;
		this.promocionPeriodoService = promocionPeriodoService;
	}
	
	
	@GetMapping({"/admin", "/admin/panel"})
	public String mostrarPanel(Model model) {
	    model.addAttribute("seccionActiva", "inicio");
	    model.addAttribute("totalCursos", adminCursoUsuarioService.listarTodosLosCursosActivos().size());
	    model.addAttribute("totalUsuarios", adminCursoUsuarioService.listarTodosLosUsuarios().size());
	    model.addAttribute("totalGrupos", adminGrupoRetoService.listarTodosLosGrupos().size());
	    model.addAttribute("totalRetos", adminGrupoRetoService.listarTodosLosRetos().size());
	    return "admin/panel";
	}
	
	@GetMapping("/admin/cursos")
	public String listarCursos(Model model) {
	    int anioActual = Year.now().getValue();
	    model.addAttribute("seccionActiva", "cursos");
	    model.addAttribute("cursos", adminCursoUsuarioService.listarTodosLosCursos());
	    model.addAttribute("periodos", adminCursoUsuarioService.listarPeriodosAcademicos());
	    model.addAttribute("periodoEjemplo", anioActual + "/" + (anioActual + 1));
	    return "admin/cursos";
	}

	@PostMapping("/admin/cursos")
	public String crearCurso(
	        @RequestParam String nombre,
	        @RequestParam String periodoAcademico,
	        RedirectAttributes redirectAttributes) {
	    try {
	        adminCursoUsuarioService.crearCurso(nombre, periodoAcademico);
	        redirectAttributes.addFlashAttribute("exito", "Curso creado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/cursos";
	}

	@PostMapping("/admin/cursos/editar")
	public String editarCurso(
	        @RequestParam Integer id,
	        @RequestParam String nombre,
	        @RequestParam String periodoAcademico,
	        @RequestParam(name = "activo", required = false, defaultValue = "true") Boolean activo,
	        RedirectAttributes redirectAttributes) {
	    try {
	        adminCursoUsuarioService.editarCurso(id, nombre, periodoAcademico, activo);
	        redirectAttributes.addFlashAttribute("exito", "Curso actualizado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/cursos";
	}

	@PostMapping("/admin/cursos/{id}/estado")
	public String cambiarEstadoCurso(@PathVariable Integer id) {
	    adminCursoUsuarioService.cambiarEstadoCurso(id);
	    return "redirect:/admin/cursos";
	}

	@PostMapping({"/admin/cursos/{id}/eliminar", "/admin/cursos/eliminar"})
	public String eliminarCurso(
	        @PathVariable(name = "id", required = false) Integer pathId,
	        @RequestParam(name = "id", required = false) Integer paramId,
	        RedirectAttributes redirectAttributes) {
	    Integer idFinal = (pathId != null) ? pathId : paramId;
	    if (idFinal == null) {
	        redirectAttributes.addFlashAttribute("error", "No se ha indicado el curso a eliminar.");
	        return "redirect:/admin/cursos";
	    }
	    try {
	        adminCursoUsuarioService.eliminarCurso(idFinal);
	        redirectAttributes.addFlashAttribute("exito", "Curso eliminado correctamente.");
	    } catch (ReglaNegocioException e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    } catch (RecursoNoEncontradoException e) {
	        redirectAttributes.addFlashAttribute("error", "El curso seleccionado no existe.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", "No se puede eliminar el curso porque ya tiene alumnos o retos asociados. Desactívalo en su lugar.");
	    }
	    return "redirect:/admin/cursos";
	}
	
	
	@GetMapping("/admin/usuarios")
	public String listarUsuarios(Model model) {
	    model.addAttribute("seccionActiva", "usuarios");
	    model.addAttribute("usuarios", adminCursoUsuarioService.listarTodosLosUsuarios());
	    model.addAttribute("cursos", adminCursoUsuarioService.listarTodosLosCursosActivos());
	    return "admin/usuarios";
	}

	@PostMapping("/admin/usuarios")
	public String crearUsuario(
	        @RequestParam String nombre,
	        @RequestParam(name = "email", required = false) String email,
	        @RequestParam(name = "correo", required = false) String correo,
	        @RequestParam(name = "password", required = false) String password,
	        @RequestParam(name = "contrasena", required = false) String contrasena,
	        @RequestParam(name = "cursoId", required = false) Integer cursoId,
	        @RequestParam(name = "idCurso", required = false) Integer idCurso,
	        @RequestParam(name = "rolSistema", required = false, defaultValue = "ESTUDIANTE") RolSistema rolSistema,
	        RedirectAttributes redirectAttributes) {

	    String emailFinal = (email != null && !email.isBlank()) ? email : correo;
	    String passFinal = (password != null && !password.isBlank()) ? password : contrasena;
	    RolSistema rolFinal = rolSistema != null ? rolSistema : RolSistema.ESTUDIANTE;
	    Integer cursoFinal = (rolFinal == RolSistema.ADMINISTRADOR) ? null : ((cursoId != null) ? cursoId : idCurso);

	    CrearUsuarioRequest request = new CrearUsuarioRequest(
	            cursoFinal,
	            nombre,
	            emailFinal,
	            passFinal,
	            rolFinal
	    );

	    try {
	        adminCursoUsuarioService.crearUsuario(request);
	        redirectAttributes.addFlashAttribute("exito",
	                (rolFinal == RolSistema.ADMINISTRADOR ? "Administrador" : "Alumno") + " creado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/usuarios";
	}

	@PostMapping("/admin/usuarios/editar")
	public String editarUsuario(
	        @RequestParam Integer id,
	        @RequestParam String nombre,
	        @RequestParam(name = "correo", required = false) String correo,
	        @RequestParam(name = "email", required = false) String email,
	        @RequestParam(name = "contrasena", required = false) String contrasena,
	        @RequestParam(name = "password", required = false) String password,
	        @RequestParam(name = "cursoId", required = false) Integer cursoId,
	        @RequestParam(name = "idCurso", required = false) Integer idCurso,
	        @RequestParam(name = "rolSistema", required = false) RolSistema rolSistema,
	        @RequestParam(name = "activo", required = false, defaultValue = "true") Boolean activo,
	        RedirectAttributes redirectAttributes) {

	    String emailFinal = (correo != null && !correo.isBlank()) ? correo : email;
	    String passFinal = (contrasena != null && !contrasena.isBlank()) ? contrasena : password;
	    Integer cursoFinal = (rolSistema == RolSistema.ADMINISTRADOR) ? null : ((cursoId != null) ? cursoId : idCurso);

	    try {
	        adminCursoUsuarioService.editarUsuario(id, nombre, emailFinal, passFinal, cursoFinal, rolSistema, activo);
	        redirectAttributes.addFlashAttribute("exito", "Usuario actualizado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/usuarios";
	}

	@PostMapping("/admin/usuarios/{id}/estado")
	public String cambiarEstadoUsuario(@PathVariable Integer id) {
	    adminCursoUsuarioService.cambiarEstadoUsuario(id);
	    return "redirect:/admin/usuarios";
	}

	@PostMapping({"/admin/usuarios/{id}/eliminar", "/admin/usuarios/eliminar"})
	public String eliminarUsuario(
	        @PathVariable(name = "id", required = false) Integer pathId,
	        @RequestParam(name = "id", required = false) Integer paramId,
	        RedirectAttributes redirectAttributes) {
	    Integer idFinal = (pathId != null) ? pathId : paramId;
	    try {
	        adminCursoUsuarioService.eliminarUsuario(idFinal);
	        redirectAttributes.addFlashAttribute("exito", "Usuario eliminado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", "No se puede eliminar el usuario porque ya tiene grupos o registros asociados. Desactívalo en su lugar.");
	    }
	    return "redirect:/admin/usuarios";
	}
	
	@GetMapping("/admin/retos")
	public String listarRetos(Model model) {
	    model.addAttribute("seccionActiva", "retos");
	    List<Reto> retos = adminGrupoRetoService.listarTodosLosRetos().stream()
	            .sorted(AdminGrupoRetoService.COMPARADOR_RETOS_DESC)
	            .collect(Collectors.toList());
	    List<Curso> cursos = adminCursoUsuarioService.listarTodosLosCursosActivos();
	    List<Grupo> grupos = adminGrupoRetoService.listarTodosLosGrupos();
	    model.addAttribute("retos", retos);
	    model.addAttribute("cursos", cursos);
	    model.addAttribute("grupos", grupos);

	    Map<Integer, List<Reto>> retosPorCurso = cursos.stream()
	            .collect(Collectors.toMap(
	                    Curso::getId,
	                    c -> retos.stream()
	                            .filter(r -> r.getCurso() != null && r.getCurso().getId().equals(c.getId()))
	                            .sorted(AdminGrupoRetoService.COMPARADOR_RETOS_DESC)
	                            .collect(Collectors.toList())
	            ));
	    model.addAttribute("retosPorCurso", retosPorCurso);

	    List<Reto> retosSinCurso = retos.stream()
	            .filter(r -> r.getCurso() == null)
	            .sorted(AdminGrupoRetoService.COMPARADOR_RETOS_DESC)
	            .collect(Collectors.toList());
	    model.addAttribute("retosSinCurso", retosSinCurso);

	    Map<Integer, List<Grupo>> gruposPorReto = grupos.stream()
	            .filter(g -> g.getReto() != null && g.getReto().getId() != null)
	            .collect(Collectors.groupingBy(g -> g.getReto().getId()));
	    model.addAttribute("gruposPorReto", gruposPorReto);
	    return "admin/retos";
	}

	@PostMapping("/admin/retos")
	public String crearReto(
	        @RequestParam(name = "cursoId", required = false) Integer cursoId,
	        @RequestParam(name = "idCurso", required = false) Integer idCurso,
	        @RequestParam String nombre,
	        @RequestParam(required = false, defaultValue = "") String descripcion,
	        RedirectAttributes redirectAttributes) {

	    Integer cursoFinal = cursoId != null ? cursoId : idCurso;

	    if (cursoFinal == null) {
	        List<Curso> activos = adminCursoUsuarioService.listarTodosLosCursosActivos();
	        if (!activos.isEmpty()) {
	            cursoFinal = activos.get(0).getId();
	        }
	    }

	    if (cursoFinal != null && nombre != null && !nombre.isBlank()) {
	        try {
	            Reto creado = adminGrupoRetoService.crearReto(cursoFinal, nombre.trim(), descripcion);
	            if (creado.getEstadoReto() == EstadoReto.INACTIVO) {
	                redirectAttributes.addFlashAttribute("exito", "Reto creado como inactivo porque el curso ya tiene un reto en curso.");
	            } else {
	                redirectAttributes.addFlashAttribute("exito", "Reto creado correctamente.");
	            }
	        } catch (Exception e) {
	            redirectAttributes.addFlashAttribute("error", e.getMessage());
	        }
	    } else {
	        redirectAttributes.addFlashAttribute("error", "Debes indicar el curso y el nombre del reto.");
	    }
	    return "redirect:/admin/retos";
	}

	@PostMapping("/admin/retos/editar")
	public String editarReto(
	        @RequestParam Integer id,
	        @RequestParam String nombre,
	        @RequestParam(required = false, defaultValue = "") String descripcion,
	        @RequestParam(name = "cursoId", required = false) Integer cursoId,
	        @RequestParam(name = "idCurso", required = false) Integer idCurso,
	        RedirectAttributes redirectAttributes) {

	    Integer cursoFinal = cursoId != null ? cursoId : idCurso;

	    if (id != null && nombre != null && !nombre.isBlank()) {
	        try {
	            adminGrupoRetoService.editarReto(id, cursoFinal, nombre.trim(), descripcion);
	            redirectAttributes.addFlashAttribute("exito", "Reto actualizado correctamente.");
	        } catch (Exception e) {
	            redirectAttributes.addFlashAttribute("error", e.getMessage());
	        }
	    }
	    return "redirect:/admin/retos";
	}

	@PostMapping("/admin/retos/{id}/finalizar")
	public String finalizarReto(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
	    try {
	        adminGrupoRetoService.finalizarReto(id);
	        redirectAttributes.addFlashAttribute("exito", "Reto finalizado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/retos";
	}

	@PostMapping("/admin/retos/{id}/activar")
	public String activarReto(@PathVariable Integer id, RedirectAttributes redirectAttributes) {
	    try {
	        adminGrupoRetoService.activarReto(id);
	        redirectAttributes.addFlashAttribute("exito", "Reto iniciado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/retos";
	}

	@PostMapping({"/admin/retos/{id}/eliminar", "/admin/retos/eliminar"})
	public String eliminarReto(
	        @PathVariable(name = "id", required = false) Integer pathId,
	        @RequestParam(name = "id", required = false) Integer paramId,
	        RedirectAttributes redirectAttributes) {
	    Integer idFinal = (pathId != null) ? pathId : paramId;
	    if (idFinal == null) {
	        redirectAttributes.addFlashAttribute("error", "No se ha indicado el reto a eliminar.");
	        return "redirect:/admin/retos";
	    }
	    try {
	        adminGrupoRetoService.eliminarReto(idFinal);
	        redirectAttributes.addFlashAttribute("exito", "Reto eliminado correctamente.");
	    } catch (ReglaNegocioException e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    } catch (RecursoNoEncontradoException e) {
	        redirectAttributes.addFlashAttribute("error", "El reto seleccionado no existe.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", "No se puede eliminar el reto porque tiene grupos o registros asociados.");
	    }
	    return "redirect:/admin/retos";
	}
	
	@GetMapping("/admin/grupos")
	public String listarGrupos(Model model) {
	    model.addAttribute("seccionActiva", "grupos");
	    List<Grupo> grupos = adminGrupoRetoService.listarTodosLosGrupos();
	    List<Curso> cursos = adminCursoUsuarioService.listarTodosLosCursosActivos();
	    List<Reto> retos = adminGrupoRetoService.listarTodosLosRetos().stream()
	            .sorted(AdminGrupoRetoService.COMPARADOR_RETOS_DESC)
	            .collect(Collectors.toList());
	    List<Usuario> alumnos = adminCursoUsuarioService.listarTodosLosUsuariosActivos();

	    model.addAttribute("grupos", grupos);
	    model.addAttribute("retos", retos);
	    model.addAttribute("cursos", cursos);
	    model.addAttribute("alumnosDisponibles", alumnos);

	    Map<Integer, List<Grupo>> gruposPorCurso = cursos.stream()
	            .collect(Collectors.toMap(
	                    Curso::getId,
	                    c -> grupos.stream()
	                            .filter(g -> g.getReto() != null && g.getReto().getCurso() != null && g.getReto().getCurso().getId().equals(c.getId()))
	                            .collect(Collectors.toList())
	            ));
	    model.addAttribute("gruposPorCurso", gruposPorCurso);

	    Map<Integer, List<Reto>> retosPorCurso = cursos.stream()
	            .collect(Collectors.toMap(
	                    Curso::getId,
	                    c -> retos.stream()
	                            .filter(r -> r.getCurso() != null && r.getCurso().getId().equals(c.getId()))
	                            .collect(Collectors.toList())
	            ));
	    model.addAttribute("retosPorCurso", retosPorCurso);

	    Map<Integer, List<Usuario>> alumnosPorCurso = cursos.stream()
	            .collect(Collectors.toMap(
	                    Curso::getId,
	                    c -> alumnos.stream()
	                            .filter(u -> u.getCurso() != null && u.getCurso().getId().equals(c.getId()))
	                            .collect(Collectors.toList())
	            ));
	    model.addAttribute("alumnosPorCurso", alumnosPorCurso);

	    List<Grupo> gruposSinCurso = grupos.stream()
	            .filter(g -> g.getReto() == null || g.getReto().getCurso() == null)
	            .collect(Collectors.toList());
	    model.addAttribute("gruposSinCurso", gruposSinCurso);

	    Map<Integer, List<MiembroGrupo>> miembrosPorGrupo = grupos.stream()
	            .collect(Collectors.toMap(
	                    Grupo::getId,
	                    g -> adminGrupoRetoService.listarMiembrosPorGrupo(g.getId())
	            ));
	    model.addAttribute("miembrosPorGrupo", miembrosPorGrupo);
	    return "admin/grupos";
	}

	@GetMapping("/admin/grupos/{id}/tablero")
	public String verTableroGrupo(
	        @PathVariable Integer id,
	        @RequestParam(name = "faseId", required = false) String faseId,
	        Model model,
	        RedirectAttributes redirectAttributes) {
	    Grupo grupo;
	    try {
	        grupo = adminGrupoRetoService.obtenerGrupoPorId(id);
	    } catch (RecursoNoEncontradoException e) {
	        redirectAttributes.addFlashAttribute("error", "El grupo seleccionado no existe.");
	        return "redirect:/admin/grupos";
	    }

	    List<Fase> fasesEntidad = adminGrupoRetoService.listarFasesPorGrupo(id);
	    List<MiembroGrupo> miembros = adminGrupoRetoService.listarMiembrosPorGrupo(id);
	    List<TareaResponse> tareas = adminGrupoRetoService.listarTareasPorGrupo(id);

	    List<TableroController.FaseVista> fases = fasesEntidad.stream()
	            .map(fase -> new TableroController.FaseVista(fase.getId(), fase.getOrden(), fase.getNombreFase()))
	            .toList();

	    Map<Integer, TableroController.ResponsableVista> miembrosPorId = miembros.stream()
	            .filter(m -> m.getUsuario() != null && m.getUsuario().getId() != null)
	            .collect(Collectors.toMap(
	                    m -> m.getUsuario().getId(),
	                    m -> new TableroController.ResponsableVista(
	                            m.getUsuario().getId(),
	                            m.getUsuario().getNombre(),
	                            calcularIniciales(m.getUsuario().getNombre()),
	                            m.getUsuario().obtenerUrlFotoPerfil(),
	                            m.getRolEnGrupo() != null ? m.getRolEnGrupo().name().toLowerCase() : null),
	                    (a, b) -> a));

	    Map<EstadoTarea, List<TableroController.TareaVista>> tareasPorEstado = tareas.stream()
	            .collect(Collectors.groupingBy(
	                    TareaResponse::estado,
	                    Collectors.mapping(t -> toTareaVistaSupervision(t, miembrosPorId), Collectors.toList())));

	    model.addAttribute("seccionActiva", "grupos");
	    model.addAttribute("grupo", grupo);
	    model.addAttribute("miembros", miembros);
	    model.addAttribute("fases", fases);
	    fases.stream()
	            .filter(fase -> fase.id() != null && fase.id().toString().equals(faseId))
	            .findFirst()
	            .ifPresent(fase -> model.addAttribute("faseFiltroId", fase.id()));
	    model.addAttribute("retoFinalizado",
	            grupo.getReto() != null && grupo.getReto().getEstadoReto() == EstadoReto.FINALIZADO);
	    model.addAttribute("tareasPendientes", tareasPorEstado.getOrDefault(EstadoTarea.PENDIENTE, List.of()));
	    model.addAttribute("tareasEnProgreso", tareasPorEstado.getOrDefault(EstadoTarea.EN_PROGRESO, List.of()));
	    model.addAttribute("tareasEnSupervision", tareasPorEstado.getOrDefault(EstadoTarea.EN_SUPERVISION, List.of()));
	    model.addAttribute("tareasCompletadas", tareasPorEstado.getOrDefault(EstadoTarea.COMPLETADA, List.of()));
	    model.addAttribute("tareasBloqueadas", tareasPorEstado.getOrDefault(EstadoTarea.BLOQUEADA, List.of()));
	    return "admin/tablero-supervision";
	}

	private static TableroController.TareaVista toTareaVistaSupervision(
	        TareaResponse tarea,
	        Map<Integer, TableroController.ResponsableVista> miembrosPorId) {
	    TableroController.FaseVista fase = new TableroController.FaseVista(
	            tarea.faseId(),
	            tarea.faseOrden(),
	            tarea.faseNombre());
	    TableroController.ResponsableVista responsable = null;
	    if (tarea.responsableId() != null) {
	        TableroController.ResponsableVista miembro = miembrosPorId.get(tarea.responsableId());
	        String nombre = miembro != null ? miembro.nombreCompleto() : "Responsable fuera del equipo";
	        String iniciales = miembro != null && miembro.iniciales() != null ? miembro.iniciales() : tarea.responsableInicial();
	        String fotoUrl = miembro != null && miembro.fotoUrl() != null ? miembro.fotoUrl() : tarea.responsableFotoUrl();
	        String rolEnGrupo = miembro != null ? miembro.rolEnGrupo() : null;
	        responsable = new TableroController.ResponsableVista(tarea.responsableId(), nombre, iniciales, fotoUrl, rolEnGrupo);
	    }
	    List<TableroController.ResponsableVista> colaboradores = (tarea.colaboradorIds() != null ? tarea.colaboradorIds() : List.<Integer>of()).stream()
	            .filter(idColab -> idColab != null && !idColab.equals(tarea.responsableId()))
	            .map(miembrosPorId::get)
	            .filter(java.util.Objects::nonNull)
	            .distinct()
	            .toList();
	    String colaboradorIdsCsv = colaboradores.stream()
	            .map(c -> String.valueOf(c.id()))
	            .collect(Collectors.joining(","));
	    List<LogTareaResponse> logs = (tarea.logs() != null ? tarea.logs() : List.<LogTareaResponse>of()).stream()
	            .sorted(Comparator.comparing(LogTareaResponse::fechaRegistro).reversed())
	            .toList();
	    List<LogTareaResponse> comentarios = logs.stream()
	            .filter(log -> log.tipoEvento() == TipoEventoLog.COMENTARIO)
	            .toList();
	    return new TableroController.TareaVista(
	            tarea.id(),
	            tarea.titulo(),
	            tarea.descripcion(),
	            fase,
	            responsable,
	            colaboradores,
	            colaboradorIdsCsv,
	            tarea.fechaCreacion(),
	            tarea.ultimoMotivoBloqueo(),
	            tarea.totalComentarios(),
	            comentarios,
	            logs);
	}

	private static String calcularIniciales(String nombre) {
	    if (nombre == null || nombre.isBlank()) {
	        return "?";
	    }
	    String[] partes = nombre.trim().split("\\s+");
	    StringBuilder sb = new StringBuilder();
	    sb.append(Character.toUpperCase(partes[0].charAt(0)));
	    if (partes.length > 1) {
	        sb.append(Character.toUpperCase(partes[1].charAt(0)));
	    }
	    return sb.toString();
	}

	@PostMapping("/admin/grupos")
	public String crearGrupo(
	        @RequestParam(name = "retoId", required = false) Integer retoId,
	        @RequestParam String nombre,
	        RedirectAttributes redirectAttributes) {
	    if (retoId == null || nombre == null || nombre.isBlank()) {
	        redirectAttributes.addFlashAttribute("error", "Debes indicar el nombre del grupo y el reto asociado.");
	        return "redirect:/admin/grupos";
	    }
	    try {
	        adminGrupoRetoService.crearGrupo(retoId, nombre.trim());
	        redirectAttributes.addFlashAttribute("exito", "Grupo creado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/grupos";
	}

	@PostMapping("/admin/grupos/editar")
	public String editarGrupo(
	        @RequestParam Integer id,
	        @RequestParam(name = "retoId", required = false) Integer retoId,
	        @RequestParam String nombre,
	        RedirectAttributes redirectAttributes) {
	    if (id == null || retoId == null || nombre == null || nombre.isBlank()) {
	        redirectAttributes.addFlashAttribute("error", "Debes indicar el nombre del grupo y el reto asociado.");
	        return "redirect:/admin/grupos";
	    }
	    try {
	        adminGrupoRetoService.editarGrupo(id, retoId, nombre.trim());
	        redirectAttributes.addFlashAttribute("exito", "Grupo actualizado correctamente.");
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/grupos";
	}

	@PostMapping("/admin/grupos/{id}/miembros")
	public String asignarMiembroAGrupo(
	        @PathVariable Integer id,
	        @RequestParam(name = "usuarioId", required = false) Integer usuarioId,
	        RedirectAttributes redirectAttributes) {
	    if (usuarioId != null) {
	        try {
	            adminGrupoRetoService.asignarMiembroAGrupo(id, usuarioId);
	        } catch (Exception e) {
	            redirectAttributes.addFlashAttribute("error", e.getMessage());
	        }
	    }
	    return "redirect:/admin/grupos";
	}

	@PostMapping("/admin/grupos/{idGrupo}/miembros/{idUsuario}/eliminar")
	public String eliminarMiembroDeGrupo(
	        @PathVariable Integer idGrupo,
	        @PathVariable Integer idUsuario,
	        RedirectAttributes redirectAttributes) {
	    try {
	        adminGrupoRetoService.eliminarMiembroDeGrupo(idGrupo, idUsuario);
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/grupos";
	}

	@PostMapping("/admin/grupos/{id}/eliminar")
	public String eliminarGrupo(
	        @PathVariable Integer id,
	        RedirectAttributes redirectAttributes) {
	    try {
	        adminGrupoRetoService.eliminarGrupo(id);
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", e.getMessage());
	    }
	    return "redirect:/admin/grupos";
	}

	@GetMapping("/admin/promocion")
	public String mostrarPromocion(
	        @RequestParam(name = "cursoOrigenId", required = false) Integer cursoOrigenId,
	        Model model) {
	    model.addAttribute("seccionActiva", "promocion");
	    List<Curso> cursos = promocionPeriodoService.listarCursosActivos();
	    model.addAttribute("cursos", cursos);

	    Curso cursoSeleccionado = null;
	    if (cursoOrigenId != null) {
	        cursoSeleccionado = cursos.stream()
	                .filter(c -> c.getId().equals(cursoOrigenId))
	                .findFirst()
	                .orElse(null);
	    }
	    if (cursoSeleccionado == null && !cursos.isEmpty()) {
	        cursoSeleccionado = cursos.get(0);
	    }

	    model.addAttribute("cursoSeleccionado", cursoSeleccionado);

	    if (cursoSeleccionado != null) {
	        boolean esTerminal = promocionPeriodoService.esCursoTerminal(cursoSeleccionado);
	        Curso cursoSugerido = promocionPeriodoService.sugerirCursoSiguiente(cursoSeleccionado, cursos);
	        String etiquetaCursoSuperior = promocionPeriodoService.formatearEtiquetaCursoSuperior(cursoSeleccionado);
	        List<Usuario> alumnos = promocionPeriodoService.listarAlumnosActivosPorCurso(cursoSeleccionado.getId());

	        model.addAttribute("esTerminal", esTerminal);
	        model.addAttribute("cursoSugerido", cursoSugerido);
	        model.addAttribute("etiquetaCursoSuperior", etiquetaCursoSuperior);
	        model.addAttribute("alumnos", alumnos);
	    } else {
	        model.addAttribute("esTerminal", false);
	        model.addAttribute("cursoSugerido", null);
	        model.addAttribute("etiquetaCursoSuperior", null);
	        model.addAttribute("alumnos", List.of());
	    }

	    return "admin/promocion";
	}

	@PostMapping("/admin/promocion/ejecutar")
	public String ejecutarPromocion(
	        @RequestParam Integer cursoOrigenId,
	        @RequestParam(name = "usuarioId", required = false) List<Integer> usuarioIds,
	        @RequestParam(name = "accion", required = false) List<String> acciones,
	        RedirectAttributes redirectAttributes) {

	    if (usuarioIds == null || usuarioIds.isEmpty()) {
	        redirectAttributes.addFlashAttribute("error", "No se han detectado alumnos para procesar en el curso seleccionado.");
	        return "redirect:/admin/promocion" + (cursoOrigenId != null ? "?cursoOrigenId=" + cursoOrigenId : "");
	    }

	    List<AlumnoPromocionItemDTO> items = new ArrayList<>();
	    for (int i = 0; i < usuarioIds.size(); i++) {
	        Integer uId = usuarioIds.get(i);
	        String acc = (acciones != null && i < acciones.size()) ? acciones.get(i) : "BAJA_ACADEMICA";
	        items.add(new AlumnoPromocionItemDTO(uId, acc, null));
	    }

	    try {
	        ResultadoCierrePeriodoDTO resultado = promocionPeriodoService.ejecutarCierrePeriodo(cursoOrigenId, items);
	        StringBuilder mensaje = new StringBuilder(String.format(
	                "Cierre de periodo procesado: %d alumnos gestionados (%d promocionados, %d fin de ciclo eliminados, %d inactivos por historial, %d repetidores, %d cambios de ciclo, %d bajas académicas)",
	                resultado.getTotalProcesados(),
	                resultado.getPromocionados(),
	                resultado.getEliminados(),
	                resultado.getDesactivados(),
	                resultado.getRepetidores(),
	                resultado.getCambioCiclo(),
	                resultado.getBajasAcademicas()));
	        if (resultado.getCursoSuperiorCreado() != null) {
	            mensaje.append(". Curso superior creado: ").append(resultado.getCursoSuperiorCreado());
	        }
	        if (resultado.getGruposPurgados() > 0) {
	            mensaje.append(". Grupos históricos purgados: ").append(resultado.getGruposPurgados());
	        }
	        mensaje.append(".");
	        redirectAttributes.addFlashAttribute("exito", mensaje.toString());
	    } catch (Exception e) {
	        redirectAttributes.addFlashAttribute("error", "Error al procesar el cierre de periodo: " + e.getMessage());
	    }

	    return "redirect:/admin/promocion" + (cursoOrigenId != null ? "?cursoOrigenId=" + cursoOrigenId : "");
	}
}
