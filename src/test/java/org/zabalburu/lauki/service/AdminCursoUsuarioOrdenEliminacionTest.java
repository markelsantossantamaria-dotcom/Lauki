package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Year;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.dto.request.CrearUsuarioRequest;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.mapper.UsuarioMapper;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AdminCursoUsuarioOrdenEliminacionTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private CursoRepository cursoRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private UsuarioMapper usuarioMapper;

	@InjectMocks
	private AdminCursoUsuarioService service;

	@Test
	void listarTodosLosCursos_ordenaActivosPorNombreLimpioEInactivosPorNombreLimpioYPeriodoDesc() {
		List<Curso> todos = List.of(
				curso(1, "2º SMR", "2026/2027", true),
				curso(2, "1º DAW", "2023/2024", false),
				curso(3, "1º DAW", "2026/2027", true),
				curso(4, "2º ASIR", "2024/2025", false),
				curso(5, "1º ASIR", "2026/2027", true),
				curso(6, "1º DAW", "2025/2026", false),
				curso(7, "2º ASIR", "2026/2027", true),
				curso(8, "1º ASIR", "2025/2026", false),
				curso(9, "1º - Administración y Finanzas!", "2026/2027", true),
				curso(10, "2º DAW", "2025/2026", false)
		);
		when(cursoRepository.findAllByOrderByPeriodoAcademicoDescNombreAsc()).thenReturn(todos);

		List<Curso> resultado = service.listarTodosLosCursos();

		List<String> activos = resultado.stream()
				.filter(Curso::isActivo)
				.map(Curso::getNombre)
				.toList();
		List<String> inactivos = resultado.stream()
				.filter(c -> !c.isActivo())
				.map(c -> c.getNombre() + " · " + c.getPeriodoAcademico())
				.toList();

		assertEquals(
				List.of(
						"1º - Administración y Finanzas!",
						"1º ASIR",
						"2º ASIR",
						"1º DAW",
						"2º SMR"
				),
				activos
		);
		assertEquals(
				List.of(
						"1º ASIR · 2025/2026",
						"2º ASIR · 2024/2025",
						"1º DAW · 2025/2026",
						"2º DAW · 2025/2026",
						"1º DAW · 2023/2024"
				),
				inactivos
		);
	}

	@Test
	void eliminarCurso_rechazaEliminacionSiTieneAlumnosAsignados() {
		Curso curso = curso(4, "1º DAW", "2026/2027", true);
		Usuario alumno = new Usuario(10, curso, "Aitor", "aitor@lauki.edu", "hash", RolSistema.ESTUDIANTE, true);
		when(cursoRepository.findById(4)).thenReturn(Optional.of(curso));
		when(usuarioRepository.findAllByCurso_Id(4)).thenReturn(List.of(alumno));

		assertThrows(ReglaNegocioException.class, () -> service.eliminarCurso(4));
		verify(cursoRepository, never()).delete(curso);
	}

	@Test
	void eliminarCurso_eliminaCursoSinDependenciasCorrectamente() {
		Curso curso = curso(7, "1º SMR", "2026/2027", true);
		when(cursoRepository.findById(7)).thenReturn(Optional.of(curso));
		when(usuarioRepository.findAllByCurso_Id(7)).thenReturn(List.of());

		service.eliminarCurso(7);

		verify(cursoRepository).delete(curso);
		verify(cursoRepository).flush();
	}

	@Test
	void formatearNombreCurso_normalizaFormatoYMayusculas() {
		assertEquals("1º DAW", AdminCursoUsuarioService.formatearNombreCurso("1º daw"));
		assertEquals("2º ASIR", AdminCursoUsuarioService.formatearNombreCurso("2 asir"));
		assertEquals("1º DAM", AdminCursoUsuarioService.formatearNombreCurso("1°dam"));
		assertEquals("2º SMR", AdminCursoUsuarioService.formatearNombreCurso("2o  smr"));
	}

	@Test
	void crearCurso_formateaNombreAntesDeGuardarYRechazaSinNumero() {
		int anioActual = Year.now().getValue();
		String periodoActual = anioActual + "/" + (anioActual + 1);
		when(cursoRepository.existsByNombreAndPeriodoAcademico("1º DAW", periodoActual)).thenReturn(false);
		when(cursoRepository.save(any(Curso.class))).thenAnswer(inv -> inv.getArgument(0));

		Curso creado = service.crearCurso("1 daw", periodoActual);
		assertEquals("1º DAW", creado.getNombre());

		assertThrows(ReglaNegocioException.class, () -> service.crearCurso("daw", periodoActual));
	}

	@Test
	void crearCurso_rechazaPeriodosSinSentidoOAnterioresAlAnioActual() {
		int anioActual = Year.now().getValue();
		String periodoAnterior = (anioActual - 1) + "/" + anioActual;
		String periodoSaltoMayor = (anioActual + 1) + "/" + (anioActual + 3);
		String periodoInvertido = (anioActual + 1) + "/" + anioActual;
		String periodoMismoAnio = anioActual + "/" + anioActual;
		String periodoMuyFuturo = (anioActual + 20) + "/" + (anioActual + 21);

		assertThrows(ReglaNegocioException.class, () -> service.crearCurso("1º DAW", periodoAnterior));
		assertThrows(ReglaNegocioException.class, () -> service.crearCurso("1º DAW", periodoSaltoMayor));
		assertThrows(ReglaNegocioException.class, () -> service.crearCurso("1º DAW", periodoInvertido));
		assertThrows(ReglaNegocioException.class, () -> service.crearCurso("1º DAW", periodoMismoAnio));
		assertThrows(ReglaNegocioException.class, () -> service.crearCurso("1º DAW", periodoMuyFuturo));
		assertThrows(ReglaNegocioException.class, () -> service.crearCurso("1º DAW", "0001/0002"));
	}

	@Test
	void crearUsuario_rechazaCorreoInvalidoOContrasenaMenorA5Caracteres() {
		CrearUsuarioRequest correoInvalido = new CrearUsuarioRequest(null, "Ana", "ana@sin-dominio", "12345", RolSistema.ADMINISTRADOR);
		CrearUsuarioRequest passCorta = new CrearUsuarioRequest(null, "Ana", "ana@lauki.edu", "1234", RolSistema.ADMINISTRADOR);

		assertThrows(ReglaNegocioException.class, () -> service.crearUsuario(correoInvalido));
		assertThrows(ReglaNegocioException.class, () -> service.crearUsuario(passCorta));
	}

	private Curso curso(Integer id, String nombre, String periodo, boolean activo) {
		Curso curso = new Curso();
		curso.setId(id);
		curso.setNombre(nombre);
		curso.setPeriodoAcademico(periodo);
		curso.setActivo(activo);
		return curso;
	}
}
