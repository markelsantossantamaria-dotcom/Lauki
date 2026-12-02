package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.exception.RetoActivoExistenteEnCursoException;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.FaseRepository;
import org.zabalburu.lauki.repository.GrupoRepository;
import org.zabalburu.lauki.repository.MiembroGrupoRepository;
import org.zabalburu.lauki.repository.RetoRepository;
import org.zabalburu.lauki.repository.TareaRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AdminGrupoRetoServiceRetosTest {

	@Mock
	private RetoRepository retoRepository;

	@Mock
	private FaseRepository faseRepository;

	@Mock
	private CursoRepository cursoRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private GrupoRepository grupoRepository;

	@Mock
	private MiembroGrupoRepository miembroGrupoRepository;

	@Mock
	private TareaRepository tareaRepository;

	@InjectMocks
	private AdminGrupoRetoService service;

	@Test
	void crearReto_seCreaActivoCuandoNoHayOtroEnCurso() {
		Curso curso = crearCurso(1, "1º DAW");
		when(cursoRepository.findById(1)).thenReturn(Optional.of(curso));
		when(retoRepository.existsByNombreAndCurso_Id("Reto 1", 1)).thenReturn(false);
		when(retoRepository.findAllByCurso_IdAndEstadoReto(1, EstadoReto.ACTIVO)).thenReturn(List.of());
		when(retoRepository.save(any(Reto.class))).thenAnswer(inv -> inv.getArgument(0));

		Reto creado = service.crearReto(1, "Reto 1", "Descripción");

		assertEquals(EstadoReto.ACTIVO, creado.getEstadoReto());
	}

	@Test
	void crearReto_seCreaInactivoCuandoYaExisteRetoEnCursoEnElCurso() {
		Curso curso = crearCurso(1, "1º DAW");
		Reto existenteActivo = new Reto(10, curso, "Reto 1", "", EstadoReto.ACTIVO);
		when(cursoRepository.findById(1)).thenReturn(Optional.of(curso));
		when(retoRepository.existsByNombreAndCurso_Id("Reto 2", 1)).thenReturn(false);
		when(retoRepository.findAllByCurso_IdAndEstadoReto(1, EstadoReto.ACTIVO)).thenReturn(List.of(existenteActivo));
		when(retoRepository.save(any(Reto.class))).thenAnswer(inv -> inv.getArgument(0));

		Reto creado = service.crearReto(1, "Reto 2", "Descripción");

		assertEquals(EstadoReto.INACTIVO, creado.getEstadoReto());
	}

	@Test
	void activarReto_rechazaSiYaExisteOtroRetoEnCursoYActivaSiEstaLibre() {
		Curso curso = crearCurso(1, "1º DAW");
		Reto activo = new Reto(10, curso, "Reto 1", "", EstadoReto.ACTIVO);
		Reto inactivo = new Reto(11, curso, "Reto 2", "", EstadoReto.INACTIVO);

		when(retoRepository.findById(11)).thenReturn(Optional.of(inactivo));
		when(retoRepository.findAllByCurso_IdAndEstadoReto(1, EstadoReto.ACTIVO)).thenReturn(List.of(activo));

		assertThrows(RetoActivoExistenteEnCursoException.class, () -> service.activarReto(11));

		when(retoRepository.findAllByCurso_IdAndEstadoReto(1, EstadoReto.ACTIVO)).thenReturn(List.of());
		when(retoRepository.save(any(Reto.class))).thenAnswer(inv -> inv.getArgument(0));

		Reto activado = service.activarReto(11);
		assertEquals(EstadoReto.ACTIVO, activado.getEstadoReto());
	}

	@Test
	void eliminarReto_rechazaSiTieneGruposYEliminaCuandoNoTieneDependencias() {
		Curso curso = crearCurso(1, "1º DAW");
		Reto reto = new Reto(12, curso, "Reto temporal", "", EstadoReto.INACTIVO);
		Grupo grupo = new Grupo();
		grupo.setId(50);

		when(retoRepository.findById(12)).thenReturn(Optional.of(reto));
		when(grupoRepository.findAllByReto_Id(12)).thenReturn(List.of(grupo));

		assertThrows(ReglaNegocioException.class, () -> service.eliminarReto(12));
		verify(retoRepository, never()).delete(reto);

		when(grupoRepository.findAllByReto_Id(12)).thenReturn(List.of());
		service.eliminarReto(12);

		verify(retoRepository).delete(reto);
		verify(retoRepository).flush();
	}

	@Test
	void listarTodosLosGrupos_ordenaDescendentePorNumeroDeRetoDinamicamente() {
		Curso curso = crearCurso(1, "2º DAW");
		Reto reto1 = new Reto(20, curso, "Reto 01: Portal de Empleo FP", "", EstadoReto.FINALIZADO);
		Reto reto2 = new Reto(15, curso, "Reto 02: Gestión Logística Integral", "", EstadoReto.FINALIZADO);
		Reto reto3 = new Reto(10, curso, "Reto 03: Mapeando el caos", "", EstadoReto.ACTIVO);
		Reto reto4 = new Reto(30, curso, "Reto 04: Despliegue en Nube Híbrida", "", EstadoReto.INACTIVO);
		Reto reto10 = new Reto(5, curso, "Reto 10: Proyecto Integrador", "", EstadoReto.INACTIVO);

		Grupo g1 = new Grupo(); g1.setId(1); g1.setNombre("Alpha Empleo"); g1.setReto(reto1);
		Grupo g2 = new Grupo(); g2.setId(2); g2.setNombre("Alpha Logística"); g2.setReto(reto2);
		Grupo g3 = new Grupo(); g3.setId(3); g3.setNombre("Equipo Beta Devs"); g3.setReto(reto3);
		Grupo g4 = new Grupo(); g4.setId(4); g4.setNombre("Equipo 1"); g4.setReto(reto4);
		Grupo g10 = new Grupo(); g10.setId(5); g10.setNombre("Equipo Final"); g10.setReto(reto10);

		when(grupoRepository.findAll()).thenReturn(List.of(g1, g2, g3, g4, g10));

		List<Integer> ordenIds = service.listarTodosLosGrupos().stream()
				.map(Grupo::getId)
				.toList();

		assertEquals(List.of(5, 4, 3, 2, 1), ordenIds);
	}

	@Test
	void crearYEditarGrupo_rechazaNombreDuplicadoEnElMismoReto() {
		Curso curso = crearCurso(1, "1º DAW");
		Reto reto = new Reto(5, curso, "Reto 5", "", EstadoReto.ACTIVO);
		Grupo existente = new Grupo();
		existente.setId(20);
		existente.setNombre("Equipo Alfa");
		existente.setReto(reto);

		Grupo otro = new Grupo();
		otro.setId(21);
		otro.setNombre("Equipo Beta");
		otro.setReto(reto);

		when(retoRepository.findById(5)).thenReturn(Optional.of(reto));
		when(grupoRepository.findAllByReto_Id(5)).thenReturn(List.of(existente, otro));

		assertThrows(ReglaNegocioException.class, () -> service.crearGrupo(5, "equipo alfa"));

		when(grupoRepository.findById(21)).thenReturn(Optional.of(otro));
		assertThrows(ReglaNegocioException.class, () -> service.editarGrupo(21, 5, "EQUIPO ALFA"));

		when(grupoRepository.save(any(Grupo.class))).thenAnswer(inv -> inv.getArgument(0));
		Grupo actualizado = service.editarGrupo(21, 5, "Equipo Gamma");
		assertEquals("Equipo Gamma", actualizado.getNombre());
	}

	private Curso crearCurso(Integer id, String nombre) {
		Curso curso = new Curso();
		curso.setId(id);
		curso.setNombre(nombre);
		curso.setPeriodoAcademico("2026/2027");
		curso.setActivo(true);
		return curso;
	}
}
