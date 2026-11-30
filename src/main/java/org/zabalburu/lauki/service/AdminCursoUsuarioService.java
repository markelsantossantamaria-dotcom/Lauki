package org.zabalburu.lauki.service;

import java.util.List;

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
import org.zabalburu.lauki.mapper.UsuarioMapper;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@Service
public class AdminCursoUsuarioService {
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
	public List<Curso> listarTodosLosCursos(){
		List<Curso> cursos = cursoRepository.findAll();
		return cursos;
	}
	
	@Transactional(readOnly = true)
	public List<Curso> listarTodosLosCursosActivos(){
		List<Curso> cursos = cursoRepository.findAllByActivo(true);
		return cursos;
	}
	
	@Transactional
	public Curso crearCurso(String nombre, String periodoAcademico) {
		String nombreLimpio = nombre != null ? nombre.trim() : "";
		String periodoLimpio = periodoAcademico != null ? periodoAcademico.trim() : "";

		if (!periodoLimpio.matches("^\\d{4}/\\d{4}$")) {
			throw new FormatoPeriodoInvalidoException(periodoAcademico);
		}

		if (cursoRepository.existsByNombreAndPeriodoAcademico(nombreLimpio, periodoLimpio)) {
			throw new RecursoDuplicadoException(Curso.class, "nombre y periodo", nombreLimpio + " (" + periodoLimpio + ")");
		}

		Curso nuevoCurso = new Curso();
		nuevoCurso.setNombre(nombreLimpio);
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

		String nombreLimpio = nombre != null ? nombre.trim() : curso.getNombre();
		String periodoLimpio = periodoAcademico != null ? periodoAcademico.trim() : curso.getPeriodoAcademico();

		if (periodoLimpio != null && !periodoLimpio.matches("^\\d{4}/\\d{4}$")) {
			throw new FormatoPeriodoInvalidoException(periodoLimpio);
		}

		if (cursoRepository.existsByNombreAndPeriodoAcademicoAndIdNot(nombreLimpio, periodoLimpio, id)) {
			throw new RecursoDuplicadoException(Curso.class, "nombre y periodo", nombreLimpio + " (" + periodoLimpio + ")");
		}

		curso.setNombre(nombreLimpio);
		curso.setPeriodoAcademico(periodoLimpio);
		if (activo != null) {
			curso.setActivo(activo);
		}

		return cursoRepository.save(curso);
	}

	@Transactional
	public void cambiarEstadoCurso(Integer idCurso) {
		Curso curso = cursoRepository.findById(idCurso)
				.orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, idCurso));
		curso.setActivo(!curso.isActivo());
		cursoRepository.save(curso);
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
		if(usuarioRepository.existsByCorreo(request.correo())) {
			throw new RecursoDuplicadoException(Usuario.class, "correo", request.correo());
		}
		
		Curso curso = null;
	    if (request.idCurso() != null) {
	        curso = cursoRepository.findById(request.idCurso())
	                .orElseThrow(() -> new RecursoNoEncontradoException(Curso.class, request.idCurso()));
	    }
	    
	    Usuario nuevoUsuario = usuarioMapper.toEntity(request, curso);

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

		if (correo != null && !correo.isBlank() && !correo.trim().equalsIgnoreCase(usuario.getCorreo())) {
			if (usuarioRepository.existsByCorreo(correo.trim())) {
				throw new RecursoDuplicadoException(Usuario.class, "correo", correo.trim());
			}
			usuario.setCorreo(correo.trim());
		}

		if (nombre != null && !nombre.isBlank()) {
			usuario.setNombre(nombre.trim());
		}

		if (contrasena != null && !contrasena.isBlank()) {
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
}
