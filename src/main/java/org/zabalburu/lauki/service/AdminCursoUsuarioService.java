package org.zabalburu.lauki.service;

import java.text.Normalizer;
import java.time.Year;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.dto.request.CrearUsuarioRequest;
import org.zabalburu.lauki.exception.FormatoPeriodoInvalidoException;
import org.zabalburu.lauki.exception.RecursoDuplicadoException;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.mapper.UsuarioMapper;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@Service
public class AdminCursoUsuarioService {
	private static final long MAX_FOTO_BYTES = 2L * 1024 * 1024;
	private static final Set<String> TIPOS_FOTO_PERMITIDOS = Set.of(
			"image/jpeg",
			"image/png",
			"image/webp"
	);

	private static final int MIN_LONGITUD_CONTRASENA_USUARIO = 5;
	private static final Pattern PATRON_CORREO = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");
	private static final Locale LOCALE_ES = Locale.forLanguageTag("es-ES");
	private static final Pattern PATRON_NOMBRE_CURSO = Pattern.compile("^(\\d+)\\s*(?:[º°.]\\s*|[oO]\\s+|\\s+)(.+)$");
	private static final Pattern PATRON_FORMATO_CURSO_FINAL = Pattern.compile("^\\d+º\\s+.+$");

	private static final Comparator<Curso> COMPARADOR_CURSOS_ACTIVOS = Comparator
			.comparing((Curso c) -> normalizarNombreParaOrden(c.getNombre()))
			.thenComparing(Curso::getNombre, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
			.thenComparing(Curso::getPeriodoAcademico, Comparator.nullsLast(Comparator.reverseOrder()));

	private static final Comparator<Curso> COMPARADOR_CURSOS_INACTIVOS = Comparator
			.comparing((Curso c) -> normalizarNombreParaOrden(c.getNombre()))
			.thenComparing(Curso::getPeriodoAcademico, Comparator.nullsLast(Comparator.reverseOrder()))
			.thenComparing(Curso::getNombre, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

	public record FotoPerfilDTO(byte[] datos, String contentType) {}

	private final UsuarioRepository usuarioRepository;
	private final CursoRepository cursoRepository;
	private final PasswordEncoder passwordEncoder;
	private final UsuarioMapper usuarioMapper;
	
	@Autowired
	public AdminCursoUsuarioService(
			UsuarioRepository usuarioRepository,
			CursoRepository cursoRepository,
			PasswordEncoder passwEncoder,
			UsuarioMapper usuarioMapper) {
		this.usuarioRepository = usuarioRepository;
		this.cursoRepository = cursoRepository;
		this.passwordEncoder = passwEncoder;
		this.usuarioMapper = usuarioMapper;
	}

	@Transactional(readOnly = true)
	public List<Curso> listarTodosLosCursos() {
		List<Curso> todos = cursoRepository.findAllByOrderByPeriodoAcademicoDescNombreAsc();
		return Stream.concat(
				todos.stream().filter(Curso::isActivo).sorted(COMPARADOR_CURSOS_ACTIVOS),
				todos.stream().filter(c -> !c.isActivo()).sorted(COMPARADOR_CURSOS_INACTIVOS)
		).toList();
	}

	static String normalizarNombreParaOrden(String nombre) {
		if (nombre == null) {
			return "";
		}
		String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "");
		return sinTildes.replaceAll("[^a-zA-Z]", "").toLowerCase(Locale.ROOT);
	}
	
	@Transactional(readOnly = true)
	public List<Curso> listarTodosLosCursosActivos(){
		List<Curso> cursos = cursoRepository.findAllByActivo(true);
		return cursos;
	}
	
	public static String formatearNombreCurso(String nombre) {
		if (nombre == null) {
			return "";
		}
		String limpio = nombre.trim().replaceAll("\\s+", " ");
		if (limpio.isEmpty()) {
			return "";
		}
		Matcher matcher = PATRON_NOMBRE_CURSO.matcher(limpio);
		if (matcher.matches()) {
			String numero = matcher.group(1);
			String siglas = matcher.group(2).trim().replaceAll("\\s+", " ").toUpperCase(LOCALE_ES);
			return numero + "º " + siglas;
		}
		return limpio.toUpperCase(LOCALE_ES);
	}

	@Transactional
	public Curso crearCurso(String nombre, String periodoAcademico) {
		String nombreFormateado = formatearNombreCurso(nombre);
		String periodoLimpio = periodoAcademico != null ? periodoAcademico.trim() : "";

		if (!PATRON_FORMATO_CURSO_FINAL.matcher(nombreFormateado).matches()) {
			throw new ReglaNegocioException("El nombre del curso debe seguir el formato Xº XXXX (ej. 1º DAW).");
		}

		validarPeriodoAcademico(periodoLimpio, true);

		if (cursoRepository.existsByNombreAndPeriodoAcademico(nombreFormateado, periodoLimpio)) {
			throw new RecursoDuplicadoException(Curso.class, "nombre y periodo", nombreFormateado + " (" + periodoLimpio + ")");
		}

		Curso nuevoCurso = new Curso();
		nuevoCurso.setNombre(nombreFormateado);
		nuevoCurso.setPeriodoAcademico(periodoLimpio);
		nuevoCurso.setActivo(true);

		return cursoRepository.save(nuevoCurso);
	}

	@Transactional
	public Curso crearCurso(String nombre) {
		return crearCurso(nombre, null);
	}

	@Transactional
	public Curso editarCurso(Integer id, String nombre, String periodoAcademico, Boolean activo) {
		Curso curso = cursoRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, id));

		String nombreFormateado = formatearNombreCurso(nombre != null ? nombre : curso.getNombre());
		String periodoLimpio = periodoAcademico != null ? periodoAcademico.trim() : curso.getPeriodoAcademico();

		if (!PATRON_FORMATO_CURSO_FINAL.matcher(nombreFormateado).matches()) {
			throw new ReglaNegocioException("El nombre del curso debe seguir el formato Xº XXXX (ej. 1º DAW).");
		}

		if (periodoLimpio != null) {
			validarPeriodoAcademico(periodoLimpio, false);
		}

		if (cursoRepository.existsByNombreAndPeriodoAcademicoAndIdNot(nombreFormateado, periodoLimpio, id)) {
			throw new RecursoDuplicadoException(Curso.class, "nombre y periodo", nombreFormateado + " (" + periodoLimpio + ")");
		}

		curso.setNombre(nombreFormateado);
		curso.setPeriodoAcademico(periodoLimpio);
		if (activo != null) {
			curso.setActivo(activo);
		}

		return cursoRepository.save(curso);
	}

	private static final int MAX_ANIOS_FUTURO_PERIODO = 5;
	private static final int ANIO_MINIMO_HISTORICO = 2000;

	private void validarPeriodoAcademico(String periodoLimpio, boolean exigirNoAnteriorAlActual) {
		if (!periodoLimpio.matches("^\\d{4}/\\d{4}$")) {
			throw new FormatoPeriodoInvalidoException(periodoLimpio);
		}
		String[] partes = periodoLimpio.split("/");
		int anioInicio = Integer.parseInt(partes[0]);
		int anioFin = Integer.parseInt(partes[1]);
		int anioActual = Year.now().getValue();
		int anioMaximoPermitido = anioActual + MAX_ANIOS_FUTURO_PERIODO;

		String periodoActual = anioActual + "/" + (anioActual + 1);

		if (anioInicio < ANIO_MINIMO_HISTORICO || anioInicio > anioMaximoPermitido) {
			throw new ReglaNegocioException("El periodo académico no es válido. Usa un rango real hasta " + anioMaximoPermitido + "/" + (anioMaximoPermitido + 1) + ".");
		}
		if (anioFin != anioInicio + 1) {
			throw new ReglaNegocioException("El periodo académico debe corresponder a dos años consecutivos (ej. " + periodoActual + ").");
		}
		if (exigirNoAnteriorAlActual && anioInicio < anioActual) {
			throw new ReglaNegocioException("No se puede crear un curso con un periodo académico anterior al año actual (" + periodoActual + ").");
		}
	}

	@Transactional
	public void cambiarEstadoCurso(Integer idCurso) {
		Curso curso = cursoRepository.findById(idCurso)
				.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, idCurso));
		curso.setActivo(!curso.isActivo());
		cursoRepository.save(curso);
	}

	@Transactional
	public void eliminarCurso(Integer idCurso) {
		Curso curso = cursoRepository.findById(idCurso)
				.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, idCurso));
		if (!usuarioRepository.findAllByCurso_Id(idCurso).isEmpty()) {
			throw new ReglaNegocioException("No se puede eliminar el curso porque tiene alumnos asignados. Desactívalo en su lugar.");
		}
		cursoRepository.delete(curso);
		cursoRepository.flush();
	}

	@Transactional(readOnly = true)
	public List<String> listarPeriodosAcademicos() {
		return cursoRepository.findDistinctPeriodosAcademicos();
	}
	
	@Transactional(readOnly = true)
	public List<Usuario> listarTodosLosUsuarios(){
		List<Usuario> usuarios = usuarioRepository.findAll();
		return usuarios;
	}
	
	@Transactional(readOnly = true)
	public List<Usuario> listarTodosLosUsuariosActivos(){
		List<Usuario> usuarios = usuarioRepository.findAllByActivo(true);
		return usuarios;
	}
	
	@Transactional
	public Usuario crearUsuario(CrearUsuarioRequest request) {
		String correoLimpio = request.correo() != null ? request.correo().trim() : "";
		if (!PATRON_CORREO.matcher(correoLimpio).matches()) {
			throw new ReglaNegocioException("Introduce un correo electrónico válido (ej. usuario@dominio.com).");
		}
		if (request.contrasena() == null || request.contrasena().length() < MIN_LONGITUD_CONTRASENA_USUARIO) {
			throw new ReglaNegocioException("La contraseña debe tener al menos " + MIN_LONGITUD_CONTRASENA_USUARIO + " caracteres.");
		}
		if (usuarioRepository.existsByCorreo(correoLimpio)) {
			throw new RecursoDuplicadoException(Usuario.class, "correo", correoLimpio);
		}
		
		Curso curso = null;
	    if (request.idCurso() != null) {
	        curso = cursoRepository.findById(request.idCurso())
	                .orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, request.idCurso()));
	    }
	    
	    Usuario nuevoUsuario = usuarioMapper.toEntity(request, curso);
	    nuevoUsuario.setCorreo(correoLimpio);
	    nuevoUsuario.setContrasena(passwordEncoder.encode(request.contrasena()));

	    return usuarioRepository.save(nuevoUsuario);
	}
	
	@Transactional
	public void cambiarEstadoUsuario(Integer idUsuario) {
		Usuario usuario = usuarioRepository.findById(idUsuario)
					.orElseThrow(() -> new RecursoNoEncontradoException(Usuario.class, idUsuario));
		usuario.setActivo(!usuario.isActivo());
		usuarioRepository.save(usuario);	
	}

	@Transactional
	public Usuario editarUsuario(Integer id, String nombre, String correo, String contrasena, Integer idCurso, RolSistema rolSistema, Boolean activo) {
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException(Usuario.class, id));

		if (correo != null && !correo.isBlank()) {
			String correoLimpio = correo.trim();
			if (!PATRON_CORREO.matcher(correoLimpio).matches()) {
				throw new ReglaNegocioException("Introduce un correo electrónico válido (ej. usuario@dominio.com).");
			}
			if (!correoLimpio.equalsIgnoreCase(usuario.getCorreo())) {
				if (usuarioRepository.existsByCorreo(correoLimpio)) {
					throw new RecursoDuplicadoException(Usuario.class, "correo", correoLimpio);
				}
				usuario.setCorreo(correoLimpio);
			}
		}

		if (nombre != null && !nombre.isBlank()) {
			usuario.setNombre(nombre.trim());
		}

		if (contrasena != null && !contrasena.isBlank()) {
			if (contrasena.length() < MIN_LONGITUD_CONTRASENA_USUARIO) {
				throw new ReglaNegocioException("La contraseña debe tener al menos " + MIN_LONGITUD_CONTRASENA_USUARIO + " caracteres.");
			}
			usuario.setContrasena(passwordEncoder.encode(contrasena));
		}

		if (idCurso != null) {
			Curso curso = cursoRepository.findById(idCurso)
					.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, idCurso));
			usuario.setCurso(curso);
		} else {
			usuario.setCurso(null);
		}

		if (rolSistema != null) {
			usuario.setRolSistema(rolSistema);
		}

		if (activo != null) {
			usuario.setActivo(activo);
		}

		return usuarioRepository.save(usuario);
	}

	@Transactional
	public void eliminarUsuario(Integer id) {
		Usuario usuario = usuarioRepository.findById(id)
				.orElseThrow(() -> new RecursoNoEncontradoException(Usuario.class, id));
		usuarioRepository.delete(usuario);
	}

	@Transactional
	public void cambiarContrasenaPropia(
			String correo,
			String contrasenaActual,
			String nuevaContrasena,
			String confirmarContrasena) {
		if (contrasenaActual == null || contrasenaActual.isBlank()
				|| nuevaContrasena == null || nuevaContrasena.isBlank()
				|| confirmarContrasena == null || confirmarContrasena.isBlank()) {
			throw new ReglaNegocioException("Debes completar todos los campos.");
		}

		Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo != null ? correo.trim() : "")
				.orElseThrow(() -> new RecursoNoEncontradoException(Usuario.class, null));

		if (!passwordEncoder.matches(contrasenaActual, usuario.getContrasena())) {
			throw new ReglaNegocioException("La contraseña actual no es correcta.");
		}

		if (!nuevaContrasena.equals(confirmarContrasena)) {
			throw new ReglaNegocioException("Las nuevas contraseñas no coinciden.");
		}

		if (nuevaContrasena.length() < 6) {
			throw new ReglaNegocioException("La nueva contraseña debe tener al menos 6 caracteres.");
		}

		if (nuevaContrasena.length() > 255) {
			throw new ReglaNegocioException("La nueva contraseña no puede exceder los 255 caracteres.");
		}

		if (passwordEncoder.matches(nuevaContrasena, usuario.getContrasena())) {
			throw new ReglaNegocioException("La nueva contraseña debe ser diferente a la actual.");
		}

		usuario.setContrasena(passwordEncoder.encode(nuevaContrasena));
		usuarioRepository.save(usuario);
	}

	@Transactional
	public Usuario actualizarFotoPerfil(String correo, byte[] contenido, String contentType) {
		if (contenido == null || contenido.length == 0) {
			throw new ReglaNegocioException("Debes seleccionar una imagen para tu foto de perfil.");
		}
		if (contenido.length > MAX_FOTO_BYTES) {
			throw new ReglaNegocioException("La imagen no puede superar los 2 MB.");
		}

		String tipoNormalizado = contentType != null ? contentType.trim().toLowerCase() : "";
		if ("image/jpg".equals(tipoNormalizado)) {
			tipoNormalizado = "image/jpeg";
		}
		if (!TIPOS_FOTO_PERMITIDOS.contains(tipoNormalizado) || !esFirmaImagenValida(contenido, tipoNormalizado)) {
			throw new ReglaNegocioException("Formato no admitido. Usa una imagen JPG, PNG o WEBP.");
		}

		Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo != null ? correo.trim() : "")
				.orElseThrow(() -> new RecursoNoEncontradoException(Usuario.class, null));

		usuario.setFotoPerfil(contenido);
		usuario.setFotoPerfilTipo(tipoNormalizado);
		usuario.setFotoPerfilVersion(System.currentTimeMillis());

		return usuarioRepository.save(usuario);
	}

	@Transactional
	public Usuario eliminarFotoPerfil(String correo) {
		Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo != null ? correo.trim() : "")
				.orElseThrow(() -> new RecursoNoEncontradoException(Usuario.class, null));

		usuario.setFotoPerfil(null);
		usuario.setFotoPerfilTipo(null);
		usuario.setFotoPerfilVersion(null);

		return usuarioRepository.save(usuario);
	}

	@Transactional(readOnly = true)
	public Optional<FotoPerfilDTO> obtenerFotoPerfil(Integer idUsuario) {
		if (idUsuario == null) {
			return Optional.empty();
		}
		return usuarioRepository.findById(idUsuario)
				.filter(u -> u.getFotoPerfil() != null && u.getFotoPerfil().length > 0 && u.getFotoPerfilTipo() != null)
				.map(u -> new FotoPerfilDTO(u.getFotoPerfil(), u.getFotoPerfilTipo()));
	}

	private boolean esFirmaImagenValida(byte[] datos, String tipo) {
		return switch (tipo) {
			case "image/jpeg" -> datos.length >= 3
					&& (datos[0] & 0xFF) == 0xFF
					&& (datos[1] & 0xFF) == 0xD8
					&& (datos[2] & 0xFF) == 0xFF;
			case "image/png" -> datos.length >= 8
					&& (datos[0] & 0xFF) == 0x89
					&& datos[1] == 0x50
					&& datos[2] == 0x4E
					&& datos[3] == 0x47;
			case "image/webp" -> datos.length >= 12
					&& datos[0] == 'R' && datos[1] == 'I' && datos[2] == 'F' && datos[3] == 'F'
					&& datos[8] == 'W' && datos[9] == 'E' && datos[10] == 'B' && datos[11] == 'P';
			default -> false;
		};
	}
}
