package org.zabalburu.lauki.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Fase;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Tarea;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.RolEnGrupo;
import org.zabalburu.lauki.dto.response.TareaResponse;
import org.zabalburu.lauki.exception.RecursoDuplicadoException;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.exception.RetoActivoExistenteEnCursoException;
import org.zabalburu.lauki.exception.RetoYaFinalizadoException;
import org.zabalburu.lauki.exception.UsuarioFueraDelCursoException;
import org.zabalburu.lauki.exception.UsuarioNoPerteneceAlGrupoException;
import org.zabalburu.lauki.exception.UsuarioYaAsignadoAlRetoException;
import org.zabalburu.lauki.mapper.TareaMapper;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.FaseRepository;
import org.zabalburu.lauki.repository.GrupoRepository;
import org.zabalburu.lauki.repository.MiembroGrupoRepository;
import org.zabalburu.lauki.repository.RetoRepository;
import org.zabalburu.lauki.repository.TareaRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@Service
public class AdminGrupoRetoService {
	private static final Pattern PATRON_NUMERO_RETO = Pattern.compile("(\\d+)");

	public static final Comparator<Reto> COMPARADOR_RETOS_DESC = Comparator
			.comparing((Reto r) -> extraerNumeroReto(r.getNombre()), Comparator.nullsLast(Comparator.reverseOrder()))
			.thenComparing(r -> r.getNombre() != null ? r.getNombre() : "", String.CASE_INSENSITIVE_ORDER.reversed())
			.thenComparing(Reto::getId, Comparator.nullsLast(Comparator.reverseOrder()));

	private final RetoRepository retoRepository;
	private final FaseRepository faseRepository;
	private final CursoRepository cursoRepository;
	private final UsuarioRepository usuarioRepository;
	private final GrupoRepository grupoRepository;
	private final MiembroGrupoRepository miembroGrupoRepository;
	private final TareaRepository tareaRepository;
	private final TareaMapper tareaMapper;
	
	@Autowired
	public AdminGrupoRetoService(
		RetoRepository retoRepository,
		FaseRepository faseRepository,
		CursoRepository cursoRepository,
		UsuarioRepository usuarioRepository,
		GrupoRepository grupoRepository,
		MiembroGrupoRepository miembroGrupoRepository,
		TareaRepository tareaRepository,
		TareaMapper tareaMapper) {
		
		this.retoRepository = retoRepository;
		this.faseRepository = faseRepository;
		this.cursoRepository = cursoRepository;
		this.usuarioRepository = usuarioRepository;
		this.grupoRepository = grupoRepository;
		this.miembroGrupoRepository = miembroGrupoRepository;
		this.tareaRepository = tareaRepository;
		this.tareaMapper = tareaMapper;
	}
	
	@Transactional(readOnly = true)
	public List<Reto> listarRetosPorCurso(Integer idCurso){
		List<Reto> retos = retoRepository.findAllByCurso_Id(idCurso);
		return retos;
	}
	
	@Transactional(readOnly = true)
	public List<Reto> listarTodosLosRetos() {
		List<Reto> retos = retoRepository.findAll();
		return retos;
	}
	
	@Transactional
	public Reto crearReto(Integer idCurso, String nombre, String descripcion) {
		Curso curso = cursoRepository.findById(idCurso)
				.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, idCurso));

		String nombreLimpio = nombre.trim();
		if (retoRepository.existsByNombreAndCurso_Id(nombreLimpio, idCurso)) {
			throw new RecursoDuplicadoException(Reto.class, "nombre", nombreLimpio);
		}

		boolean existeRetoActivo = !retoRepository.findAllByCurso_IdAndEstadoReto(idCurso, EstadoReto.ACTIVO).isEmpty();

		Reto nuevoReto = new Reto();
		nuevoReto.setCurso(curso);
		nuevoReto.setNombre(nombreLimpio);
		nuevoReto.setDescripcion(descripcion != null ? descripcion.trim() : "");
		nuevoReto.setEstadoReto(existeRetoActivo ? EstadoReto.INACTIVO : EstadoReto.ACTIVO);

		return retoRepository.save(nuevoReto);
	}

	@Transactional
	public Reto crearReto(Integer idCurso, String nombre, String descripcion, Integer idGrupo) {
		Reto nuevoReto = crearReto(idCurso, nombre, descripcion);
		if (idGrupo != null && idGrupo > 0) {
			grupoRepository.findById(idGrupo).ifPresent(g -> {
				g.setReto(nuevoReto);
				grupoRepository.save(g);
			});
		}
		return nuevoReto;
	}

	@Transactional
	public Reto editarReto(Integer idReto, Integer idCurso, String nombre, String descripcion) {
		Reto reto = retoRepository.findById(idReto)
				.orElseThrow(() -> new RecursoNoEncontradoException(Reto.class, idReto));

		if (idCurso != null) {
			Curso curso = cursoRepository.findById(idCurso)
					.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, idCurso));
			reto.setCurso(curso);
		}

		String nombreLimpio = (nombre != null) ? nombre.trim() : "";
		if (!nombreLimpio.isBlank()) {
			Integer cursoId = reto.getCurso().getId();
			if (!reto.getNombre().equalsIgnoreCase(nombreLimpio) && retoRepository.existsByNombreAndCurso_Id(nombreLimpio, cursoId)) {
				throw new RecursoDuplicadoException(Reto.class, "nombre", nombreLimpio);
			}
			reto.setNombre(nombreLimpio);
		}

		if (descripcion != null) {
			reto.setDescripcion(descripcion.trim());
		}

		return retoRepository.save(reto);
	}

	@Transactional
	public Reto editarReto(Integer idReto, Integer idCurso, String nombre, String descripcion, Integer idGrupo) {
		Reto reto = retoRepository.findById(idReto)
				.orElseThrow(() -> new RecursoNoEncontradoException(Reto.class, idReto));

		if (idCurso != null) {
			Curso curso = cursoRepository.findById(idCurso)
					.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, idCurso));
			reto.setCurso(curso);
		}

		String nombreLimpio = (nombre != null) ? nombre.trim() : "";
		if (!nombreLimpio.isBlank()) {
			Integer cursoId = reto.getCurso().getId();
			if (!reto.getNombre().equalsIgnoreCase(nombreLimpio) && retoRepository.existsByNombreAndCurso_Id(nombreLimpio, cursoId)) {
				throw new RecursoDuplicadoException(Reto.class, "nombre", nombreLimpio);
			}
			reto.setNombre(nombreLimpio);
		}

		if (descripcion != null) {
			reto.setDescripcion(descripcion.trim());
		}

		Reto guardado = retoRepository.save(reto);

		List<Grupo> gruposAsignados = grupoRepository.findAllByReto_Id(idReto);
		for (Grupo g : gruposAsignados) {
			if (idGrupo == null || !g.getId().equals(idGrupo)) {
				g.setReto(null);
				grupoRepository.save(g);
			}
		}

		if (idGrupo != null && idGrupo > 0) {
			Grupo grupo = grupoRepository.findById(idGrupo)
					.orElseThrow(() -> new RecursoNoEncontradoException(Grupo.class, idGrupo));
			grupo.setReto(guardado);
			grupoRepository.save(grupo);
		}

		return guardado;
	}
	
	@Transactional
	public Grupo crearGrupo(Integer idReto, String nombre) {
	    Reto reto = retoRepository.findById(idReto)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Reto.class, idReto));

	    String nombreLimpio = nombre != null ? nombre.trim() : "";
	    if (nombreLimpio.isBlank()) {
	        throw new ReglaNegocioException("El nombre del grupo es obligatorio.");
	    }

	    boolean nombreDuplicado = grupoRepository.findAllByReto_Id(idReto).stream()
	            .anyMatch(g -> g.getNombre() != null && g.getNombre().trim().equalsIgnoreCase(nombreLimpio));
	    if (nombreDuplicado || grupoRepository.existsByNombreAndReto_Id(nombreLimpio, idReto)) {
	        throw new ReglaNegocioException("Ya existe un grupo con el nombre: \"" + nombreLimpio + "\" asignado a ese reto.");
	    }

	    Grupo nuevoGrupo = new Grupo();
	    nuevoGrupo.setReto(reto);
	    nuevoGrupo.setNombre(nombreLimpio);
	    nuevoGrupo.setFechaCreacion(LocalDateTime.now());

	    Grupo grupoGuardado = grupoRepository.save(nuevoGrupo);

	    List<String> nombresFases = List.of(
	            "Análisis y Diseño",
	            "Desarrollo",
	            "Pruebas y Despliegue"
	    );

	    List<Fase> fasesBase = new ArrayList<>();
	    for (int i = 0; i < nombresFases.size(); i++) {
	        Fase fase = new Fase();
	        fase.setGrupo(grupoGuardado);
	        fase.setNombreFase(nombresFases.get(i));
	        fase.setOrden(i + 1); 
	        fasesBase.add(fase);
	    }

	    faseRepository.saveAll(fasesBase);

	    return grupoGuardado;
	}

	@Transactional
	public Grupo editarGrupo(Integer idGrupo, Integer idReto, String nombre) {
	    Grupo grupo = grupoRepository.findById(idGrupo)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Grupo.class, idGrupo));

	    String nombreLimpio = nombre != null ? nombre.trim() : "";
	    if (nombreLimpio.isBlank()) {
	        throw new ReglaNegocioException("El nombre del grupo es obligatorio.");
	    }

	    Reto retoDestino = grupo.getReto();
	    if (idReto != null) {
	        retoDestino = retoRepository.findById(idReto)
	                .orElseThrow(() -> new RecursoNoEncontradoException(Reto.class, idReto));
	    }
	    if (retoDestino == null) {
	        throw new ReglaNegocioException("Debes seleccionar un reto asociado para el grupo.");
	    }

	    final Integer retoDestinoId = retoDestino.getId();
	    boolean nombreDuplicado = grupoRepository.findAllByReto_Id(retoDestinoId).stream()
	            .anyMatch(g -> !g.getId().equals(idGrupo)
	                    && g.getNombre() != null
	                    && g.getNombre().trim().equalsIgnoreCase(nombreLimpio));
	    if (nombreDuplicado) {
	        throw new ReglaNegocioException("Ya existe un grupo con el nombre: \"" + nombreLimpio + "\" asignado a ese reto.");
	    }

	    boolean cambiaReto = grupo.getReto() == null || !grupo.getReto().getId().equals(retoDestinoId);
	    if (cambiaReto) {
	        List<MiembroGrupo> miembros = miembroGrupoRepository.findAllByGrupo_Id(idGrupo);
	        for (MiembroGrupo miembro : miembros) {
	            if (miembro.getUsuario() != null
	                    && miembroGrupoRepository.existsByUsuario_IdAndGrupo_Reto_Id(miembro.getUsuario().getId(), retoDestinoId)) {
	                throw new ReglaNegocioException("El alumno '" + miembro.getUsuario().getNombre() + "' ya pertenece a otro grupo en el reto '" + retoDestino.getNombre() + "'.");
	            }
	        }
	    }

	    grupo.setNombre(nombreLimpio);
	    grupo.setReto(retoDestino);
	    return grupoRepository.save(grupo);
	}
	
	@Transactional
	public MiembroGrupo asignarMiembroAGrupo(Integer idGrupo, Integer idUsuario) {
	    Grupo grupo = grupoRepository.findById(idGrupo)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Grupo.class, idGrupo));

	    Usuario usuario = usuarioRepository.findById(idUsuario)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Usuario.class, idUsuario));

	    Reto reto = grupo.getReto();

	    if (reto.getEstadoReto() == EstadoReto.FINALIZADO) {
	        throw new RetoYaFinalizadoException(reto.getId());
	    }

	    if (usuario.getCurso() == null || !usuario.getCurso().getId().equals(reto.getCurso().getId())) {
	        throw new UsuarioFueraDelCursoException(usuario.getNombre(), reto.getNombre());
	    }

	    if (miembroGrupoRepository.existsByUsuario_IdAndGrupo_Id(idUsuario, idGrupo)) {
	        throw new RecursoDuplicadoException(MiembroGrupo.class, "usuario", usuario.getNombre());
	    }

	    if (miembroGrupoRepository.existsByUsuario_IdAndGrupo_Reto_Id(idUsuario, reto.getId())) {
	        throw new UsuarioYaAsignadoAlRetoException(usuario.getNombre(), reto.getNombre());
	    }

	    MiembroGrupo nuevoMiembro = new MiembroGrupo();
	    nuevoMiembro.setGrupo(grupo);
	    nuevoMiembro.setUsuario(usuario);
	    nuevoMiembro.setRolEnGrupo(RolEnGrupo.COLABORADOR);

	    return miembroGrupoRepository.save(nuevoMiembro);
	}
	
	@Transactional
	public void eliminarMiembroDeGrupo(Integer idGrupo, Integer idUsuario) {
	    Grupo grupo = grupoRepository.findById(idGrupo)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Grupo.class, idGrupo));

	    if (grupo.getReto().getEstadoReto() == EstadoReto.FINALIZADO) {
	        throw new RetoYaFinalizadoException(grupo.getReto().getId());
	    }

	    if (!usuarioRepository.existsById(idUsuario)) {
	        throw new RecursoNoEncontradoException(Usuario.class, idUsuario);
	    }

	    MiembroGrupo miembro = miembroGrupoRepository.findByUsuario_IdAndGrupo_Id(idUsuario, idGrupo)
	            .orElseThrow(() -> new UsuarioNoPerteneceAlGrupoException(idUsuario, idGrupo));

	    miembroGrupoRepository.delete(miembro);
	}

	@Transactional
	public Reto finalizarReto(Integer idReto) {
	    Reto reto = retoRepository.findById(idReto)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Reto.class, idReto));

	    if (reto.getEstadoReto() == EstadoReto.FINALIZADO) {
	        throw new RetoYaFinalizadoException(idReto);
	    }

	    reto.setEstadoReto(EstadoReto.FINALIZADO);
	    return retoRepository.save(reto);
	}

	@Transactional
	public Reto activarReto(Integer idReto) {
	    Reto reto = retoRepository.findById(idReto)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Reto.class, idReto));

	    if (reto.getEstadoReto() == EstadoReto.FINALIZADO) {
	        throw new RetoYaFinalizadoException(idReto);
	    }
	    if (reto.getEstadoReto() == EstadoReto.ACTIVO) {
	        return reto;
	    }

	    if (reto.getCurso() != null && reto.getCurso().getId() != null) {
	        Reto retoActivoExistente = retoRepository.findAllByCurso_IdAndEstadoReto(reto.getCurso().getId(), EstadoReto.ACTIVO)
	                .stream()
	                .filter(r -> !r.getId().equals(idReto))
	                .findFirst()
	                .orElse(null);
	        if (retoActivoExistente != null) {
	            throw new RetoActivoExistenteEnCursoException(reto.getCurso().getNombre(), retoActivoExistente.getNombre());
	        }
	    }

	    reto.setEstadoReto(EstadoReto.ACTIVO);
	    return retoRepository.save(reto);
	}

	@Transactional
	public void eliminarReto(Integer idReto) {
	    Reto reto = retoRepository.findById(idReto)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Reto.class, idReto));

	    if (!grupoRepository.findAllByReto_Id(idReto).isEmpty()) {
	        throw new ReglaNegocioException("No se puede eliminar el reto porque ya tiene grupos asociados. Elimina primero sus grupos o finalízalo.");
	    }

	    retoRepository.delete(reto);
	    retoRepository.flush();
	}
	
	@Transactional(readOnly = true)
	public List<Grupo> listarTodosLosGrupos() {
	    return grupoRepository.findAll().stream()
	            .sorted(Comparator
	                    .comparing(Grupo::getReto, Comparator.nullsLast(COMPARADOR_RETOS_DESC))
	                    .thenComparing(g -> g.getNombre() != null ? g.getNombre() : "", String.CASE_INSENSITIVE_ORDER)
	                    .thenComparing(Grupo::getId, Comparator.nullsLast(Comparator.reverseOrder())))
	            .toList();
	}

	static Integer extraerNumeroReto(String nombre) {
	    if (nombre == null || nombre.isBlank()) {
	        return null;
	    }
	    Matcher matcher = PATRON_NUMERO_RETO.matcher(nombre);
	    if (matcher.find()) {
	        try {
	            return Integer.parseInt(matcher.group(1));
	        } catch (NumberFormatException e) {
	            return null;
	        }
	    }
	    return null;
	}

	@Transactional(readOnly = true)
	public Grupo obtenerGrupoPorId(Integer idGrupo) {
	    return grupoRepository.findById(idGrupo)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Grupo.class, idGrupo));
	}

	@Transactional(readOnly = true)
	public List<Fase> listarFasesPorGrupo(Integer idGrupo) {
	    if (!grupoRepository.existsById(idGrupo)) {
	        throw new RecursoNoEncontradoException(Grupo.class, idGrupo);
	    }
	    return faseRepository.findAllByGrupo_IdOrderByOrdenAsc(idGrupo);
	}

	@Transactional(readOnly = true)
	public List<TareaResponse> listarTareasPorGrupo(Integer idGrupo) {
	    if (!grupoRepository.existsById(idGrupo)) {
	        throw new RecursoNoEncontradoException(Grupo.class, idGrupo);
	    }
	    return tareaRepository.findAllByFase_Grupo_Id(idGrupo).stream()
	            .map(tareaMapper::toDTO)
	            .toList();
	}

	@Transactional(readOnly = true)
	public List<MiembroGrupo> listarMiembrosPorGrupo(Integer idGrupo) {
	    if (!grupoRepository.existsById(idGrupo)) {
	        throw new RecursoNoEncontradoException(Grupo.class, idGrupo);
	    }
	    return miembroGrupoRepository.findAllByGrupo_Id(idGrupo);
	}

	@Transactional
	public void eliminarGrupo(Integer idGrupo) {
	    Grupo grupo = grupoRepository.findById(idGrupo)
	            .orElseThrow(() -> new RecursoNoEncontradoException(Grupo.class, idGrupo));

	    List<MiembroGrupo> miembros = miembroGrupoRepository.findAllByGrupo_Id(idGrupo);
	    if (!miembros.isEmpty()) {
	        miembroGrupoRepository.deleteAll(miembros);
	    }

	    List<Tarea> tareas = tareaRepository.findAllByFase_Grupo_Id(idGrupo);
	    if (!tareas.isEmpty()) {
	        tareaRepository.deleteAll(tareas);
	    }

	    List<Fase> fases = faseRepository.findAllByGrupo_IdOrderByOrdenAsc(idGrupo);
	    if (!fases.isEmpty()) {
	        faseRepository.deleteAll(fases);
	    }

	    grupoRepository.delete(grupo);
	}
}
