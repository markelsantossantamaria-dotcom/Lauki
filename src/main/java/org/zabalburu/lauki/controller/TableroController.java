package org.zabalburu.lauki.controller;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.enums.EstadoTarea;
import org.zabalburu.lauki.domain.enums.TipoEventoLog;
import org.zabalburu.lauki.dto.request.BloqueoTareaRequest;
import org.zabalburu.lauki.dto.request.ComentarioRequest;
import org.zabalburu.lauki.dto.request.CrearTareaRequest;
import org.zabalburu.lauki.dto.response.LogTareaResponse;
import org.zabalburu.lauki.dto.response.TareaResponse;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
import org.zabalburu.lauki.service.EquipoFaseService;
import org.zabalburu.lauki.service.KanbanTareaService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class TableroController {

    private static final String VISTA_INICIO = "estudiante/inicio";
    private static final String REDIRECCION_INICIO = "redirect:/estudiante/inicio";
    private static final String VISTA_TABLERO = "estudiante/tablero";
    private static final String REDIRECCION_TABLERO = "redirect:/estudiante/tablero";

    private final EquipoFaseService equipoFaseService;
    private final KanbanTareaService kanbanTareaService;

    public record FaseVista(
    		Integer id, 
    		Integer numeroOrden, 
    		String nombre
    		) {}

    public record ResponsableVista(
    		Integer id, 
    		String nombreCompleto, 
    		String iniciales,
    		String fotoUrl,
    		String rolEnGrupo
    		) {}

    public record TareaVista(
    		Integer id, 
    		String titulo, 
    		String descripcion, 
    		FaseVista fase,
            ResponsableVista responsable, 
            List<ResponsableVista> colaboradores,
            String colaboradorIdsCsv,
            LocalDateTime fechaCreacion, 
            String motivoBloqueo,
            long totalComentarios, 
            List<LogTareaResponse> comentarios,
            List<LogTareaResponse> logs
            ) {}

    @GetMapping({"/estudiante", "/estudiante/"})
    public String redirigirInicio() {
        return REDIRECCION_INICIO;
    }

    @GetMapping("/estudiante/inicio")
    public String inicio(Model model) {
        model.addAttribute("seccionActiva", "inicio");
        return VISTA_INICIO;
    }

    @GetMapping({"/tablero", "/estudiante/tablero"})
    public String tablero(Authentication authentication, @RequestParam(name = "faseId", required = false) String faseId,
            Model model) {
        model.addAttribute("seccionActiva", "tablero");

        String correo = authentication.getName();
        Integer idGrupo;
        try {
            MiembroGrupo miembroActivo = equipoFaseService.obtenerGrupoActivo(correo);
            idGrupo = miembroActivo.getGrupo().getId();
            if (miembroActivo.getUsuario() != null && miembroActivo.getUsuario().getCurso() != null) {
                Curso c = miembroActivo.getUsuario().getCurso();
                String infoCurso = c.getNombre() + (c.getPeriodoAcademico() != null ? " · " + c.getPeriodoAcademico() : "");
                model.addAttribute("cursoEstudiante", infoCurso);
            }
        } catch (RecursoNoEncontradoException exception) {
            model.addAttribute("fases", List.of());
            model.addAttribute("miembrosEquipo", List.of());
            agregarColumnas(model, Map.of());
            model.addAttribute("toastError", "No tienes un grupo con un reto activo");
            return VISTA_TABLERO;
        }

        List<FaseVista> fases = equipoFaseService.listarFases(correo).stream()
                .map(fase -> new FaseVista(fase.id(), 
                		fase.orden(), 
                		fase.nombreFase()))
                .toList();
        
        List<ResponsableVista> miembrosEquipo = equipoFaseService
        		.listarMiembros(correo)
        		.stream()
                .map(miembro -> new ResponsableVista(miembro.usuarioId(),
                		miembro.nombreCompleto(), 
                		miembro.inicial(),
                		miembro.fotoUrl(),
                		miembro.rol() != null ? miembro.rol().name().toLowerCase() : null))
                .toList();
        
        Map<Integer, ResponsableVista> miembrosPorId = miembrosEquipo.stream()
                .collect(Collectors.toMap(ResponsableVista::id, Function.identity()));
        Map<EstadoTarea, List<TareaVista>> tareasPorEstado = kanbanTareaService
        		.listarTareas(correo, idGrupo).stream()
                .collect(Collectors.groupingBy(TareaResponse::estado,
                        Collectors.mapping(tarea -> toTareaVista(tarea, miembrosPorId), 
                        Collectors.toList())));

        model.addAttribute("fases", fases);
        fases.stream().filter(fase -> fase.id().toString().equals(faseId)).findFirst()
                .ifPresent(fase -> model.addAttribute("faseFiltroId", fase.id()));
        model.addAttribute("miembrosEquipo", miembrosEquipo);
        agregarColumnas(model, tareasPorEstado);
        return VISTA_TABLERO;
    }

    @PostMapping("/estudiante/tareas/crear")
    public String crearTarea(Authentication authentication, @Valid @ModelAttribute CrearTareaRequest solicitud,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        kanbanTareaService.crearTarea(authentication.getName(), solicitud);
        return confirmarCambio(request, redirectAttributes, "Tarea creada correctamente");
    }

    @PostMapping("/estudiante/tareas/editar")
    public String editarTarea(Authentication authentication, 
    		@RequestParam("id") Integer id,
            @RequestParam("titulo") String titulo, 
            @RequestParam("faseId") Integer faseId,
            @RequestParam(name = "responsableId", required = false) Integer responsableId,
            @RequestParam(name = "colaboradorIds", required = false) List<Integer> colaboradorIds,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        kanbanTareaService.editarTarea(authentication.getName(), id, titulo, faseId, responsableId, colaboradorIds);
        return confirmarCambio(request, redirectAttributes, "Tarea actualizada correctamente");
    }

    @PostMapping("/estudiante/tareas/eliminar")
    public String eliminarTarea(Authentication authentication, 
    		@RequestParam("id") Integer id,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        kanbanTareaService.eliminarTarea(authentication.getName(), id);
        return confirmarCambio(request, redirectAttributes, "Tarea eliminada correctamente");
    }

    @PostMapping("/estudiante/tareas/descripcion")
    public String actualizarDescripcion(Authentication authentication, 
    		@RequestParam("id") Integer id,
            @RequestParam("descripcion") String descripcion, 
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        kanbanTareaService.actualizarDescripcion(authentication.getName(), id, descripcion);
        return confirmarCambio(request, redirectAttributes, "Descripción actualizada correctamente");
    }

    @PostMapping("/estudiante/tareas/comentar")
    public String comentar(Authentication authentication, 
    		@RequestParam("tareaId") Integer tareaId,
            @RequestParam("contenido") String contenido, 
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        kanbanTareaService.comentar(authentication.getName(), tareaId, new ComentarioRequest(contenido));
        return confirmarCambio(request, redirectAttributes, "Comentario añadido correctamente");
    }

    @PostMapping("/estudiante/tareas/bloquear")
    public String bloquear(Authentication authentication, @Valid @ModelAttribute BloqueoTareaRequest solicitud,
            HttpServletRequest request, RedirectAttributes redirectAttributes) {
        kanbanTareaService.bloquear(authentication.getName(), solicitud);
        return confirmarCambio(request, redirectAttributes, "Tarea bloqueada correctamente");
    }

    private static void agregarColumnas(Model model, Map<EstadoTarea, List<TareaVista>> tareasPorEstado) {
        model.addAttribute("tareasPendientes", tareasPorEstado.getOrDefault(EstadoTarea.PENDIENTE, List.of()));
        model.addAttribute("tareasEnProgreso", tareasPorEstado.getOrDefault(EstadoTarea.EN_PROGRESO, List.of()));
        model.addAttribute("tareasEnSupervision", tareasPorEstado.getOrDefault(EstadoTarea.EN_SUPERVISION, List.of()));
        model.addAttribute("tareasCompletadas", tareasPorEstado.getOrDefault(EstadoTarea.COMPLETADA, List.of()));
        model.addAttribute("tareasBloqueadas", tareasPorEstado.getOrDefault(EstadoTarea.BLOQUEADA, List.of()));
    }

    private static TareaVista toTareaVista(
    		TareaResponse tarea, 
    		Map<Integer, ResponsableVista> miembrosPorId) {
        FaseVista fase = new FaseVista(tarea.faseId(), 
        		tarea.faseOrden(), 
        		tarea.faseNombre());
        ResponsableVista responsable = null;
        if (tarea.responsableId() != null) {
            ResponsableVista miembro = miembrosPorId.get(tarea.responsableId());
            String nombre = miembro != null ? miembro.nombreCompleto() : "Responsable fuera del equipo";
            String fotoUrl = miembro != null && miembro.fotoUrl() != null ? miembro.fotoUrl() : tarea.responsableFotoUrl();
            String rolEnGrupo = miembro != null ? miembro.rolEnGrupo() : null;
            responsable = new ResponsableVista(tarea.responsableId(), nombre, tarea.responsableInicial(), fotoUrl, rolEnGrupo);
        }
        List<ResponsableVista> colaboradores = (tarea.colaboradorIds() != null ? tarea.colaboradorIds() : List.<Integer>of()).stream()
                .filter(idColab -> idColab != null && !idColab.equals(tarea.responsableId()))
                .map(miembrosPorId::get)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        String colaboradorIdsCsv = colaboradores.stream()
                .map(c -> String.valueOf(c.id()))
                .collect(Collectors.joining(","));
        List<LogTareaResponse> logs = tarea.logs().stream()
                .sorted(Comparator.comparing(LogTareaResponse::fechaRegistro).reversed())
                .toList();
        List<LogTareaResponse> comentarios = logs.stream()
                .filter(log -> log.tipoEvento() == TipoEventoLog.COMENTARIO)
                .toList();
        return new TareaVista(tarea.id(), 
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

    private static String confirmarCambio(HttpServletRequest request, RedirectAttributes redirectAttributes, String mensaje) {
        redirectAttributes.addFlashAttribute("toastExito", mensaje);
        return redirigirAlTablero(request, redirectAttributes);
    }

    public static String redirigirAlTablero(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        String faseFiltroId = request.getParameter("faseFiltroId");
        if (faseFiltroId != null && faseFiltroId.matches("[1-9][0-9]{0,9}")) {
            // El GET valida la pertenencia de la fase al grupo y decide si aplica el filtro.
            redirectAttributes.addAttribute("faseId", faseFiltroId);
        }
        return REDIRECCION_TABLERO;
    }
}
