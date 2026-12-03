package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Fase;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.exception.RetoYaFinalizadoException;
import org.zabalburu.lauki.exception.UsuarioFueraDelCursoException;
import org.zabalburu.lauki.mapper.TareaMapper;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.FaseRepository;
import org.zabalburu.lauki.repository.GrupoRepository;
import org.zabalburu.lauki.repository.MiembroGrupoRepository;
import org.zabalburu.lauki.repository.RetoRepository;
import org.zabalburu.lauki.repository.TareaRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AdminGrupoRetoServiceTest {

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

	@Mock
	private TareaMapper tareaMapper;

	@InjectMocks
	private AdminGrupoRetoService service;

	@Test
	@SuppressWarnings("unchecked")
	void crearGrupoGeneraLasTresFasesBase() {
		Curso curso = new Curso(1, "2º DAW", "2026/2027", true);
		Reto reto = new Reto(10, curso, "Reto 01", "Descripcion", EstadoReto.ACTIVO);

		when(retoRepository.findById(10)).thenReturn(Optional.of(reto));
		when(grupoRepository.findAllByReto_Id(10)).thenReturn(List.of());
		when(grupoRepository.existsByNombreAndReto_Id("Equipo 1", 10)).thenReturn(false);
		when(grupoRepository.save(any(Grupo.class))).thenAnswer(inv -> {
			Grupo g = inv.getArgument(0);
			g.setId(100);
			return g;
		});

		Grupo creado = service.crearGrupo(10, "Equipo 1");

		ArgumentCaptor<List<Fase>> fasesCaptor = ArgumentCaptor.forClass(List.class);
		verify(faseRepository).saveAll(fasesCaptor.capture());

		assertEquals("Equipo 1", creado.getNombre());
		assertEquals(3, fasesCaptor.getValue().size());
		assertEquals("Análisis y Diseño", fasesCaptor.getValue().get(0).getNombreFase());
		assertEquals("Desarrollo", fasesCaptor.getValue().get(1).getNombreFase());
		assertEquals("Pruebas y Despliegue", fasesCaptor.getValue().get(2).getNombreFase());
	}

	@Test
	void asignarMiembroFallaSiAlumnoEsDeOtroCurso() {
		Curso cursoDaw = new Curso(1, "2º DAW", "2026/2027", true);
		Curso cursoAsir = new Curso(2, "2º ASIR", "2026/2027", true);
		Reto reto = new Reto(10, cursoDaw, "Reto 01", "", EstadoReto.ACTIVO);
		Grupo grupo = new Grupo(20, reto, "Equipo 1", LocalDateTime.now());
		Usuario alumnoAsir = new Usuario(5, cursoAsir, "Carlos Vega", "carlos@zabalburu.org", "hash", RolSistema.ESTUDIANTE, true);

		when(grupoRepository.findById(20)).thenReturn(Optional.of(grupo));
		when(usuarioRepository.findById(5)).thenReturn(Optional.of(alumnoAsir));

		assertThrows(UsuarioFueraDelCursoException.class, () -> service.asignarMiembroAGrupo(20, 5));
	}

	@Test
	void asignarMiembroFallaSiRetoEstaFinalizado() {
		Curso curso = new Curso(1, "2º DAW", "2026/2027", true);
		Reto reto = new Reto(10, curso, "Reto 01", "", EstadoReto.FINALIZADO);
		Grupo grupo = new Grupo(20, reto, "Equipo 1", LocalDateTime.now());
		Usuario alumno = new Usuario(5, curso, "Marta Gil", "marta@zabalburu.org", "hash", RolSistema.ESTUDIANTE, true);

		when(grupoRepository.findById(20)).thenReturn(Optional.of(grupo));
		when(usuarioRepository.findById(5)).thenReturn(Optional.of(alumno));

		assertThrows(RetoYaFinalizadoException.class, () -> service.asignarMiembroAGrupo(20, 5));
	}

	@Test
	void finalizarRetoCambiaEstadoAFinalizado() {
		Curso curso = new Curso(1, "2º DAW", "2026/2027", true);
		Reto reto = new Reto(10, curso, "Reto 01", "", EstadoReto.ACTIVO);

		when(retoRepository.findById(10)).thenReturn(Optional.of(reto));
		when(retoRepository.save(any(Reto.class))).thenAnswer(inv -> inv.getArgument(0));

		Reto finalizado = service.finalizarReto(10);

		assertEquals(EstadoReto.FINALIZADO, finalizado.getEstadoReto());
		verify(retoRepository).save(reto);
	}
}
