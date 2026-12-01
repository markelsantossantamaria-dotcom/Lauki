package org.zabalburu.lauki.controller;

import java.util.ArrayList;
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
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.dto.AlumnoPromocionItemDTO;
import org.zabalburu.lauki.dto.ResultadoCierrePeriodoDTO;
import org.zabalburu.lauki.dto.request.CrearUsuarioRequest;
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
	    model.addAttribute("seccionActiva", "cursos");
	    model.addAttribute("cursos", adminCursoUsuarioService.listarTodosLosCursos());
	    model.addAttribute("periodos", adminCursoUsuarioService.listarPeriodosAcademicos());
	    return "admin/cursos";
	}

	@PostMapping("/admin/cursos")
	public String crearCurso(
	        @RequestParam String nombre,
	        @RequestParam String periodoAcademico,
	        RedirectAttributes redirectAttributes) {
	    try {
	        adminCursoUsuarioService.crearCurso(nombre, periodoAcademico);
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
	        @RequestParam(name = "rolSistema", required = false, defaultValue = "ESTUDIANTE") RolSistema rolSistema) {

	    String emailFinal = (email != null && !email.isBlank()) ? email : correo;
	    String passFinal = (password != null && !password.isBlank()) ? password : contrasena;
	    Integer cursoFinal = (rolSistema == RolSistema.ADMINISTRADOR) ? null : ((cursoId != null) ? cursoId : idCurso);

	    CrearUsuarioRequest request = new CrearUsuarioRequest(
	            cursoFinal,
	            nombre,
	            emailFinal,
	            passFinal,
	            rolSistema != null ? rolSistema : RolSistema.ESTUDIANTE
	    );

	    adminCursoUsuarioService.crearUsuario(request);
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
	        @RequestParam(name = "activo", required = false, defaultValue = "true") Boolean activo) {

	    String emailFinal = (correo != null && !correo.isBlank()) ? correo : email;
	    String passFinal = (contrasena != null && !contrasena.isBlank()) ? contrasena : password;
	    Integer cursoFinal = (rolSistema == RolSistema.ADMINISTRADOR) ? null : ((cursoId != null) ? cursoId : idCurso);

	    adminCursoUsuarioService.editarUsuario(id, nombre, emailFinal, passFinal, cursoFinal, rolSistema, activo);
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
	    List<Reto> retos = adminGrupoRetoService.listarTodosLosRetos();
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
	                            .collect(Collectors.toList())
	            ));
	    model.addAttribute("retosPorCurso", retosPorCurso);

	    List<Reto> retosSinCurso = retos.stream()
	            .filter(r -> r.getCurso() == null)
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
	        @RequestParam(required = false, defaultValue = "") String descripcion) {

	    Integer cursoFinal = cursoId != null ? cursoId : idCurso;

	    if (cursoFinal == null) {
	        List<Curso> activos = adminCursoUsuarioService.listarTodosLosCursosActivos();
	        if (!activos.isEmpty()) {
	            cursoFinal = activos.get(0).getId();
	        }
	    }

	    if (cursoFinal != null && nombre != null && !nombre.isBlank()) {
	        try {
	            adminGrupoRetoService.crearReto(cursoFinal, nombre.trim(), descripcion);
	        } catch (Exception e) {
	        }
	    }
	    return "redirect:/admin/retos";
	}

	@PostMapping("/admin/retos/editar")
	public String editarReto(
	        @RequestParam Integer id,
	        @RequestParam String nombre,
	        @RequestParam(required = false, defaultValue = "") String descripcion,
	        @RequestParam(name = "cursoId", required = false) Integer cursoId,
	        @RequestParam(name = "idCurso", required = false) Integer idCurso) {

	    Integer cursoFinal = cursoId != null ? cursoId : idCurso;

	    if (id != null && nombre != null && !nombre.isBlank()) {
	        try {
	            adminGrupoRetoService.editarReto(id, cursoFinal, nombre.trim(), descripcion);
	        } catch (Exception e) {
	        }
	    }
	    return "redirect:/admin/retos";
	}

	@PostMapping("/admin/retos/{id}/finalizar")
	public String finalizarReto(@PathVariable Integer id) {
	    adminGrupoRetoService.finalizarReto(id);
	    return "redirect:/admin/retos";
	}
	
	@GetMapping("/admin/grupos")
	public String listarGrupos(Model model) {
	    model.addAttribute("seccionActiva", "grupos");
	    List<Grupo> grupos = adminGrupoRetoService.listarTodosLosGrupos();
	    List<Curso> cursos = adminCursoUsuarioService.listarTodosLosCursosActivos();
	    List<Reto> retos = adminGrupoRetoService.listarTodosLosRetos();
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

	@PostMapping("/admin/grupos")
	public String crearGrupo(
	        @RequestParam(name = "retoId", required = false) Integer retoId,
	        @RequestParam String nombre) {
	    if (retoId != null && nombre != null && !nombre.isBlank()) {
	        adminGrupoRetoService.crearGrupo(retoId, nombre.trim());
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
	        @RequestParam(name = "finalizarRetos", required = false, defaultValue = "false") Boolean finalizarRetos,
	        @RequestParam(name = "usuarioId", required = false) List<Integer> usuarioIds,
	        @RequestParam(name = "accion", required = false) List<String> acciones,
	        @RequestParam(name = "cursoDestinoId", required = false) List<Integer> cursoDestinoIds,
	        RedirectAttributes redirectAttributes) {

	    if (usuarioIds == null || usuarioIds.isEmpty()) {
	        redirectAttributes.addFlashAttribute("error", "No se han detectado alumnos para procesar en el curso seleccionado.");
	        return "redirect:/admin/promocion" + (cursoOrigenId != null ? "?cursoOrigenId=" + cursoOrigenId : "");
	    }

	    List<AlumnoPromocionItemDTO> items = new ArrayList<>();
	    for (int i = 0; i < usuarioIds.size(); i++) {
	        Integer uId = usuarioIds.get(i);
	        String acc = (acciones != null && i < acciones.size()) ? acciones.get(i) : "DESACTIVAR";
	        Integer cDestino = (cursoDestinoIds != null && i < cursoDestinoIds.size()) ? cursoDestinoIds.get(i) : null;
	        items.add(new AlumnoPromocionItemDTO(uId, acc, cDestino));
	    }

	    try {
	        ResultadoCierrePeriodoDTO resultado = promocionPeriodoService.ejecutarCierrePeriodo(cursoOrigenId, finalizarRetos, items);
	        StringBuilder mensaje = new StringBuilder(String.format(
	                "Cierre de periodo procesado: %d alumnos gestionados (%d promocionados, %d eliminados, %d inactivos por historial, %d repetidores, %d cambios de formación)",
	                resultado.getTotalProcesados(),
	                resultado.getPromocionados(),
	                resultado.getEliminados(),
	                resultado.getDesactivados(),
	                resultado.getRepetidores(),
	                resultado.getCambioCiclo()));
	        if (resultado.getCursoSuperiorCreado() != null) {
	            mensaje.append(". Curso superior creado: ").append(resultado.getCursoSuperiorCreado());
	        }
	        if (resultado.getRetosFinalizados() > 0) {
	            mensaje.append(". Retos finalizados: ").append(resultado.getRetosFinalizados());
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
