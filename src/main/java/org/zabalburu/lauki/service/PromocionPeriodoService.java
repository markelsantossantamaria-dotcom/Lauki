package org.zabalburu.lauki.service;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Fase;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.LogTarea;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Tarea;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.dto.AlumnoPromocionItemDTO;
import org.zabalburu.lauki.dto.ResultadoCierrePeriodoDTO;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.FaseRepository;
import org.zabalburu.lauki.repository.GrupoRepository;
import org.zabalburu.lauki.repository.LogTareaRepository;
import org.zabalburu.lauki.repository.MiembroGrupoRepository;
import org.zabalburu.lauki.repository.RetoRepository;
import org.zabalburu.lauki.repository.TareaRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@Service
public class PromocionPeriodoService {

	private static final Pattern PATRON_PERIODO = Pattern.compile("^(\\d{4})/(\\d{4})$");
	private static final Pattern PATRON_CICLO = Pattern.compile("(?i)(daw|dam|asir|smr|ci|af|gadm)");

	private final UsuarioRepository usuarioRepository;
	private final CursoRepository cursoRepository;
	private final RetoRepository retoRepository;
	private final GrupoRepository grupoRepository;
	private final MiembroGrupoRepository miembroGrupoRepository;
	private final FaseRepository faseRepository;
	private final TareaRepository tareaRepository;
	private final LogTareaRepository logTareaRepository;

	@Autowired
	public PromocionPeriodoService(
			UsuarioRepository usuarioRepository,
			CursoRepository cursoRepository,
			RetoRepository retoRepository,
			GrupoRepository grupoRepository,
			MiembroGrupoRepository miembroGrupoRepository,
			FaseRepository faseRepository,
			TareaRepository tareaRepository,
			LogTareaRepository logTareaRepository) {
		this.usuarioRepository = usuarioRepository;
		this.cursoRepository = cursoRepository;
		this.retoRepository = retoRepository;
		this.grupoRepository = grupoRepository;
		this.miembroGrupoRepository = miembroGrupoRepository;
		this.faseRepository = faseRepository;
		this.tareaRepository = tareaRepository;
		this.logTareaRepository = logTareaRepository;
	}

	@Transactional(readOnly = true)
	public List<Curso> listarCursosActivos() {
		return cursoRepository.findAllByActivo(true).stream()
				.sorted(Comparator.comparing(Curso::getPeriodoAcademico, Comparator.nullsLast(Comparator.reverseOrder()))
						.thenComparing(Curso::getNombre, String.CASE_INSENSITIVE_ORDER))
				.toList();
	}

	@Transactional(readOnly = true)
	public List<Usuario> listarAlumnosActivosPorCurso(Integer idCurso) {
		return usuarioRepository.findAllByCurso_IdAndRolSistemaAndActivo(idCurso, RolSistema.ESTUDIANTE, true).stream()
				.sorted(Comparator.comparing(Usuario::getNombre, String.CASE_INSENSITIVE_ORDER))
				.toList();
	}

	public boolean esCursoTerminal(Curso curso) {
		if (curso == null || curso.getNombre() == null) {
			return false;
		}
		String nombre = curso.getNombre().trim().toLowerCase();
		return nombre.startsWith("2º") || nombre.startsWith("2°") || nombre.startsWith("2.") || nombre.matches("^2\\s+.*") || nombre.contains("segundo");
	}

	public String calcularNombreCursoSuperior(String nombreOrigen) {
		if (nombreOrigen == null || nombreOrigen.isBlank()) {
			return null;
		}
		String limpio = nombreOrigen.trim();
		if (limpio.matches("^1(?=[º°.\\s]|$).*")) {
			return limpio.replaceFirst("^1", "2");
		}
		if (limpio.matches("(?i)^primero\\b.*")) {
			return limpio.replaceFirst("(?i)^primero\\b", "Segundo");
		}
		return "2º " + limpio;
	}

	public String calcularPeriodoSiguiente(String periodoOrigen) {
		if (periodoOrigen == null || periodoOrigen.isBlank()) {
			return null;
		}
		Matcher matcher = PATRON_PERIODO.matcher(periodoOrigen.trim());
		if (!matcher.matches()) {
			return null;
		}
		int inicio = Integer.parseInt(matcher.group(1)) + 1;
		int fin = Integer.parseInt(matcher.group(2)) + 1;
		return inicio + "/" + fin;
	}

	public String formatearEtiquetaCursoSuperior(Curso cursoOrigen) {
		if (cursoOrigen == null || esCursoTerminal(cursoOrigen)) {
			return null;
		}
		String nombreSuperior = calcularNombreCursoSuperior(cursoOrigen.getNombre());
		if (nombreSuperior == null) {
			return null;
		}
		String periodoSiguiente = calcularPeriodoSiguiente(cursoOrigen.getPeriodoAcademico());
		return formatearNombrePeriodo(nombreSuperior, periodoSiguiente);
	}

	public Curso sugerirCursoSiguiente(Curso cursoOrigen, List<Curso> cursosDisponibles) {
		if (cursoOrigen == null || cursoOrigen.getNombre() == null || cursosDisponibles == null || esCursoTerminal(cursoOrigen)) {
			return null;
		}

		String nombreSuperior = calcularNombreCursoSuperior(cursoOrigen.getNombre());
		String periodoSiguiente = calcularPeriodoSiguiente(cursoOrigen.getPeriodoAcademico());
		String nombreSuperiorNormalizado = normalizarNombre(nombreSuperior);

		Curso coincidenciaExacta = cursosDisponibles.stream()
				.filter(c -> !Objects.equals(c.getId(), cursoOrigen.getId()))
				.filter(c -> Objects.equals(normalizarPeriodo(c.getPeriodoAcademico()), periodoSiguiente))
				.filter(c -> normalizarNombre(c.getNombre()).equals(nombreSuperiorNormalizado))
				.findFirst()
				.orElse(null);

		if (coincidenciaExacta != null) {
			return coincidenciaExacta;
		}

		Matcher matcher = PATRON_CICLO.matcher(cursoOrigen.getNombre().trim());
		if (!matcher.find()) {
			return null;
		}

		String ciclo = matcher.group(1).toLowerCase();

		return cursosDisponibles.stream()
				.filter(c -> !Objects.equals(c.getId(), cursoOrigen.getId()))
				.filter(this::esCursoTerminal)
				.filter(c -> Objects.equals(normalizarPeriodo(c.getPeriodoAcademico()), periodoSiguiente))
				.filter(c -> c.getNombre() != null && c.getNombre().toLowerCase().contains(ciclo))
				.findFirst()
				.orElse(null);
	}

	@Transactional
	public ResultadoCierrePeriodoDTO ejecutarCierrePeriodo(
			Integer cursoOrigenId,
			Boolean finalizarRetos,
			List<AlumnoPromocionItemDTO> items) {

		ResultadoCierrePeriodoDTO resultado = new ResultadoCierrePeriodoDTO();

		if (cursoOrigenId == null || items == null || items.isEmpty()) {
			return resultado;
		}

		Curso cursoOrigen = cursoRepository.findById(cursoOrigenId).orElse(null);

		if (Boolean.TRUE.equals(finalizarRetos)) {
			List<Reto> retos = retoRepository.findAllByCurso_Id(cursoOrigenId);
			int finalizados = 0;
			for (Reto r : retos) {
				if (r.getEstadoReto() != EstadoReto.FINALIZADO) {
					r.setEstadoReto(EstadoReto.FINALIZADO);
					retoRepository.save(r);
					finalizados++;
				}
			}
			if (finalizados > 0) {
				retoRepository.flush();
			}
			resultado.setRetosFinalizados(finalizados);
		}

		int total = 0;
		int promocionados = 0;
		int repetidores = 0;
		int cambioCiclo = 0;
		Curso cursoSuperiorResuelto = null;
		Set<Integer> egresadosIniciales = new LinkedHashSet<>();

		for (AlumnoPromocionItemDTO item : items) {
			if (item == null || item.getUsuarioId() == null || item.getAccion() == null) {
				continue;
			}

			Usuario usuario = usuarioRepository.findById(item.getUsuarioId()).orElse(null);
			if (usuario == null) {
				continue;
			}

			total++;
			String accion = item.getAccion().trim().toUpperCase();

			switch (accion) {
				case "DESACTIVAR" -> {
					usuario.setActivo(false);
					usuarioRepository.save(usuario);
					if (usuario.getRolSistema() == RolSistema.ESTUDIANTE) {
						egresadosIniciales.add(usuario.getId());
					}
				}
				case "PROMOCIONAR" -> {
					Curso destino = null;
					if (item.getCursoDestinoId() != null && item.getCursoDestinoId() > 0) {
						destino = cursoRepository.findById(item.getCursoDestinoId()).orElse(null);
					} else if (cursoOrigen != null && !esCursoTerminal(cursoOrigen)) {
						if (cursoSuperiorResuelto == null) {
							cursoSuperiorResuelto = obtenerOCrearCursoSuperior(cursoOrigen, resultado);
						}
						destino = cursoSuperiorResuelto;
					}
					if (destino != null) {
						usuario.setCurso(destino);
					}
					usuario.setActivo(true);
					usuarioRepository.save(usuario);
					promocionados++;
				}
				case "CAMBIO_CICLO" -> {
					if (item.getCursoDestinoId() != null && item.getCursoDestinoId() > 0) {
						Curso destino = cursoRepository.findById(item.getCursoDestinoId()).orElse(null);
						if (destino != null) {
							usuario.setCurso(destino);
						}
					}
					usuario.setActivo(true);
					usuarioRepository.save(usuario);
					cambioCiclo++;
				}
				case "REPETIR" -> {
					if (item.getCursoDestinoId() != null && item.getCursoDestinoId() > 0 && !item.getCursoDestinoId().equals(cursoOrigenId)) {
						Curso nuevoCursoRepeticion = cursoRepository.findById(item.getCursoDestinoId()).orElse(null);
						if (nuevoCursoRepeticion != null) {
							usuario.setCurso(nuevoCursoRepeticion);
						}
					}
					usuario.setActivo(true);
					usuarioRepository.save(usuario);
					repetidores++;
				}
				default -> {
				}
			}
		}

		usuarioRepository.flush();

		if (!egresadosIniciales.isEmpty()) {
			purgarRecursivamente(egresadosIniciales, resultado);
		}

		resultado.setTotalProcesados(total);
		resultado.setPromocionados(promocionados);
		resultado.setRepetidores(repetidores);
		resultado.setCambioCiclo(cambioCiclo);

		return resultado;
	}

	private Curso obtenerOCrearCursoSuperior(Curso cursoOrigen, ResultadoCierrePeriodoDTO resultado) {
		String nombreSuperior = calcularNombreCursoSuperior(cursoOrigen.getNombre());
		String periodoSiguiente = calcularPeriodoSiguiente(cursoOrigen.getPeriodoAcademico());

		if (nombreSuperior == null) {
			return null;
		}

		List<Curso> existentes = cursoRepository.findAllByNombreNormalizadoAndPeriodoAcademico(nombreSuperior, periodoSiguiente);
		if (!existentes.isEmpty()) {
			Curso existente = existentes.get(0);
			if (!existente.isActivo()) {
				existente.setActivo(true);
				existente = cursoRepository.saveAndFlush(existente);
			}
			return existente;
		}

		Curso nuevoCurso = new Curso();
		nuevoCurso.setNombre(nombreSuperior);
		nuevoCurso.setPeriodoAcademico(periodoSiguiente);
		nuevoCurso.setActivo(true);

		Curso guardado = cursoRepository.saveAndFlush(nuevoCurso);
		resultado.setCursoSuperiorCreado(formatearNombrePeriodo(guardado.getNombre(), guardado.getPeriodoAcademico()));
		return guardado;
	}

	private void purgarRecursivamente(Set<Integer> egresadosIniciales, ResultadoCierrePeriodoDTO resultado) {
		Queue<Integer> colaUsuarios = new ArrayDeque<>(egresadosIniciales);
		Set<Integer> usuariosVisitados = new LinkedHashSet<>(egresadosIniciales);
		Set<Integer> gruposEvaluados = new HashSet<>();
		Set<Integer> retosAfectados = new HashSet<>();
		int gruposPurgados = 0;

		while (!colaUsuarios.isEmpty()) {
			Integer usuarioId = colaUsuarios.poll();
			Set<Integer> gruposDelUsuario = obtenerGruposAsociadosAUsuario(usuarioId);

			for (Integer grupoId : gruposDelUsuario) {
				if (!gruposEvaluados.add(grupoId)) {
					continue;
				}

				Grupo grupo = grupoRepository.findById(grupoId).orElse(null);
				if (grupo == null || !esGrupoPurgable(grupo)) {
					continue;
				}

				Set<Integer> usuariosInactivosDelGrupo = obtenerEstudiantesInactivosDelGrupo(grupoId);
				for (Integer otroUsuarioId : usuariosInactivosDelGrupo) {
					if (usuariosVisitados.add(otroUsuarioId)) {
						colaUsuarios.add(otroUsuarioId);
					}
				}

				if (grupo.getReto() != null && grupo.getReto().getId() != null) {
					retosAfectados.add(grupo.getReto().getId());
				}

				eliminarGrupoEnCascada(grupo);
				gruposPurgados++;
			}
		}

		int retosPurgados = 0;
		for (Integer retoId : retosAfectados) {
			Reto reto = retoRepository.findById(retoId).orElse(null);
			if (reto != null
					&& reto.getEstadoReto() == EstadoReto.FINALIZADO
					&& grupoRepository.findAllByReto_Id(retoId).isEmpty()) {
				retoRepository.delete(reto);
				retosPurgados++;
			}
		}
		if (retosPurgados > 0) {
			retoRepository.flush();
		}

		int eliminados = 0;
		int desactivadosMantenidos = 0;

		for (Integer usuarioId : usuariosVisitados) {
			Usuario usuario = usuarioRepository.findById(usuarioId).orElse(null);
			if (usuario == null || usuario.getRolSistema() != RolSistema.ESTUDIANTE || usuario.isActivo()) {
				continue;
			}

			if (!tieneReferenciasEnHistorial(usuarioId)) {
				usuarioRepository.delete(usuario);
				eliminados++;
			} else if (egresadosIniciales.contains(usuarioId)) {
				desactivadosMantenidos++;
			}
		}
		if (eliminados > 0) {
			usuarioRepository.flush();
		}

		resultado.setEliminados(eliminados);
		resultado.setDesactivados(desactivadosMantenidos);
		resultado.setGruposPurgados(gruposPurgados);
		resultado.setRetosPurgados(retosPurgados);
	}

	private Set<Integer> obtenerGruposAsociadosAUsuario(Integer usuarioId) {
		Set<Integer> grupoIds = new LinkedHashSet<>();

		for (MiembroGrupo miembro : miembroGrupoRepository.findAllByUsuario_Id(usuarioId)) {
			if (miembro.getGrupo() != null && miembro.getGrupo().getId() != null) {
				grupoIds.add(miembro.getGrupo().getId());
			}
		}

		for (Tarea tarea : tareaRepository.findAllByUsuario_Id(usuarioId)) {
			if (tarea.getFase() != null && tarea.getFase().getGrupo() != null && tarea.getFase().getGrupo().getId() != null) {
				grupoIds.add(tarea.getFase().getGrupo().getId());
			}
		}

		for (LogTarea log : logTareaRepository.findAllByUsuario_Id(usuarioId)) {
			if (log.getTarea() != null
					&& log.getTarea().getFase() != null
					&& log.getTarea().getFase().getGrupo() != null
					&& log.getTarea().getFase().getGrupo().getId() != null) {
				grupoIds.add(log.getTarea().getFase().getGrupo().getId());
			}
		}

		return grupoIds;
	}

	private boolean esGrupoPurgable(Grupo grupo) {
		Reto reto = grupo.getReto();
		if (reto != null && reto.getEstadoReto() != EstadoReto.FINALIZADO) {
			return false;
		}

		Integer grupoId = grupo.getId();

		for (MiembroGrupo miembro : miembroGrupoRepository.findAllByGrupo_Id(grupoId)) {
			if (esEstudianteActivo(miembro.getUsuario())) {
				return false;
			}
		}

		for (Tarea tarea : tareaRepository.findAllByFase_Grupo_Id(grupoId)) {
			if (esEstudianteActivo(tarea.getUsuario())) {
				return false;
			}
		}

		for (LogTarea log : logTareaRepository.findAllByTarea_Fase_Grupo_Id(grupoId)) {
			if (esEstudianteActivo(log.getUsuario())) {
				return false;
			}
		}

		return true;
	}

	private Set<Integer> obtenerEstudiantesInactivosDelGrupo(Integer grupoId) {
		Set<Integer> usuariosInactivos = new LinkedHashSet<>();

		for (MiembroGrupo miembro : miembroGrupoRepository.findAllByGrupo_Id(grupoId)) {
			if (esEstudianteInactivo(miembro.getUsuario())) {
				usuariosInactivos.add(miembro.getUsuario().getId());
			}
		}

		for (Tarea tarea : tareaRepository.findAllByFase_Grupo_Id(grupoId)) {
			if (esEstudianteInactivo(tarea.getUsuario())) {
				usuariosInactivos.add(tarea.getUsuario().getId());
			}
		}

		for (LogTarea log : logTareaRepository.findAllByTarea_Fase_Grupo_Id(grupoId)) {
			if (esEstudianteInactivo(log.getUsuario())) {
				usuariosInactivos.add(log.getUsuario().getId());
			}
		}

		return usuariosInactivos;
	}

	private void eliminarGrupoEnCascada(Grupo grupo) {
		Integer grupoId = grupo.getId();

		List<MiembroGrupo> miembros = miembroGrupoRepository.findAllByGrupo_Id(grupoId);
		if (!miembros.isEmpty()) {
			miembroGrupoRepository.deleteAll(miembros);
			miembroGrupoRepository.flush();
		}

		List<Tarea> tareas = tareaRepository.findAllByFase_Grupo_Id(grupoId);
		if (!tareas.isEmpty()) {
			tareaRepository.deleteAll(tareas);
			tareaRepository.flush();
		}

		List<Fase> fases = faseRepository.findAllByGrupo_IdOrderByOrdenAsc(grupoId);
		if (!fases.isEmpty()) {
			faseRepository.deleteAll(fases);
			faseRepository.flush();
		}

		grupoRepository.delete(grupo);
		grupoRepository.flush();
	}

	private boolean tieneReferenciasEnHistorial(Integer usuarioId) {
		return miembroGrupoRepository.existsByUsuario_Id(usuarioId)
				|| tareaRepository.existsByUsuario_Id(usuarioId)
				|| logTareaRepository.existsByUsuario_Id(usuarioId);
	}

	private boolean esEstudianteActivo(Usuario usuario) {
		return usuario != null && usuario.getRolSistema() == RolSistema.ESTUDIANTE && usuario.isActivo();
	}

	private boolean esEstudianteInactivo(Usuario usuario) {
		return usuario != null && usuario.getRolSistema() == RolSistema.ESTUDIANTE && !usuario.isActivo();
	}

	private String normalizarNombre(String nombre) {
		return nombre == null ? "" : nombre.replace(" ", "").toLowerCase();
	}

	private String normalizarPeriodo(String periodo) {
		return (periodo == null || periodo.isBlank()) ? null : periodo.trim();
	}

	private String formatearNombrePeriodo(String nombre, String periodo) {
		return periodo != null && !periodo.isBlank() ? nombre + " (" + periodo + ")" : nombre;
	}
}
