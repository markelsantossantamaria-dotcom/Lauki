package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Tarea;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.RolEnGrupo;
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

@ExtendWith(MockitoExtension.class)
class PromocionPeriodoServiceTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private CursoRepository cursoRepository;

	@Mock
	private RetoRepository retoRepository;

	@Mock
	private GrupoRepository grupoRepository;

	@Mock
	private MiembroGrupoRepository miembroGrupoRepository;

	@Mock
	private FaseRepository faseRepository;

	@Mock
	private TareaRepository tareaRepository;

	@Mock
	private LogTareaRepository logTareaRepository;

	@InjectMocks
	private PromocionPeriodoService service;

	@Test
	void calcularCursoYPeriodoSiguiente_incrementaAnioAcademicoYGrado() {
		assertEquals("2º ASIR", service.calcularNombreCursoSuperior("1º ASIR"));
		assertEquals("2º DAW", service.calcularNombreCursoSuperior("1º DAW"));
		assertEquals("2027/2028", service.calcularPeriodoSiguiente("2026/2027"));
	}

	@Test
	void sugerirCursoSiguiente_soloSugiereSiCoincideElPeriodoSiguiente() {
		Curso primeroAsir2627 = new Curso(1, "1º ASIR", "2026/2027", true);
		Curso segundoAsir2627 = new Curso(2, "2º ASIR", "2026/2027", true);
		Curso segundoAsir2728 = new Curso(3, "2º ASIR", "2027/2028", true);

		assertNull(service.sugerirCursoSiguiente(primeroAsir2627, List.of(primeroAsir2627, segundoAsir2627)));
		assertEquals(segundoAsir2728, service.sugerirCursoSiguiente(primeroAsir2627, List.of(primeroAsir2627, segundoAsir2627, segundoAsir2728)));
	}

	@Test
	void ejecutarCierrePeriodo_enPrimeroCreaCursoSuperiorYDesasignaRepetidorCambioYBaja() {
		Curso primeroAsir = new Curso(1, "1º ASIR", "2026/2027", true);
		Usuario ana = crearEstudiante(10, "Ana", primeroAsir, true);
		Usuario jon = crearEstudiante(11, "Jon", primeroAsir, true);
		Usuario maite = crearEstudiante(12, "Maite", primeroAsir, true);
		Usuario unai = crearEstudiante(13, "Unai", primeroAsir, true);

		when(cursoRepository.findById(1)).thenReturn(Optional.of(primeroAsir));
		when(cursoRepository.findAllByNombreNormalizadoAndPeriodoAcademico("2º ASIR", "2027/2028")).thenReturn(List.of());
		when(cursoRepository.saveAndFlush(any(Curso.class))).thenAnswer(inv -> {
			Curso c = inv.getArgument(0);
			c.setId(99);
			return c;
		});
		when(usuarioRepository.findById(10)).thenReturn(Optional.of(ana));
		when(usuarioRepository.findById(11)).thenReturn(Optional.of(jon));
		when(usuarioRepository.findById(12)).thenReturn(Optional.of(maite));
		when(usuarioRepository.findById(13)).thenReturn(Optional.of(unai));

		ResultadoCierrePeriodoDTO resultado = service.ejecutarCierrePeriodo(
				1,
				List.of(
						new AlumnoPromocionItemDTO(10, "PROMOCIONAR", null),
						new AlumnoPromocionItemDTO(11, "REPETIR", null),
						new AlumnoPromocionItemDTO(12, "CAMBIO_CICLO", null),
						new AlumnoPromocionItemDTO(13, "BAJA_ACADEMICA", null)
				));

		ArgumentCaptor<Curso> cursoCaptor = ArgumentCaptor.forClass(Curso.class);
		verify(cursoRepository).saveAndFlush(cursoCaptor.capture());
		assertEquals("2º ASIR", cursoCaptor.getValue().getNombre());
		assertEquals("2027/2028", cursoCaptor.getValue().getPeriodoAcademico());
		assertTrue(cursoCaptor.getValue().isActivo());

		assertEquals(99, ana.getCurso().getId());
		assertTrue(ana.isActivo());
		assertNull(jon.getCurso());
		assertTrue(jon.isActivo());
		assertNull(maite.getCurso());
		assertTrue(maite.isActivo());
		assertNull(unai.getCurso());
		assertFalse(unai.isActivo());
		assertEquals(1, resultado.getPromocionados());
		assertEquals(1, resultado.getRepetidores());
		assertEquals(1, resultado.getCambioCiclo());
		assertEquals(1, resultado.getBajasAcademicas());
		assertEquals("2º ASIR (2027/2028)", resultado.getCursoSuperiorCreado());
	}

	@Test
	void ejecutarCierrePeriodo_egresadosSinRepetidoresEliminaGrupoRetoYUsuarios() {
		Curso segundoDaw = new Curso(2, "2º DAW", "2026/2027", true);
		Usuario ana = crearEstudiante(10, "Ana", segundoDaw, true);
		Usuario mikel = crearEstudiante(11, "Mikel", segundoDaw, true);

		Reto reto = new Reto(5, segundoDaw, "Reto 01", "Desc", EstadoReto.FINALIZADO);
		Grupo grupo = new Grupo(20, reto, "Equipo A", LocalDateTime.now());
		Fase fase = new Fase(30, grupo, "Desarrollo", 1);
		Tarea tarea = new Tarea();
		tarea.setId(40);
		tarea.setFase(fase);
		tarea.setUsuario(ana);

		MiembroGrupo mAna = new MiembroGrupo(1, grupo, ana, RolEnGrupo.COLABORADOR);
		MiembroGrupo mMikel = new MiembroGrupo(2, grupo, mikel, RolEnGrupo.COLABORADOR);

		when(cursoRepository.findById(2)).thenReturn(Optional.of(segundoDaw));
		when(usuarioRepository.findById(10)).thenReturn(Optional.of(ana));
		when(usuarioRepository.findById(11)).thenReturn(Optional.of(mikel));

		when(miembroGrupoRepository.findAllByUsuario_Id(10)).thenReturn(List.of(mAna));
		when(miembroGrupoRepository.findAllByUsuario_Id(11)).thenReturn(List.of(mMikel));
		when(tareaRepository.findAllByUsuario_Id(10)).thenReturn(List.of(tarea));
		when(tareaRepository.findAllByUsuario_Id(11)).thenReturn(List.of());
		when(logTareaRepository.findAllByUsuario_Id(10)).thenReturn(List.of());
		when(logTareaRepository.findAllByUsuario_Id(11)).thenReturn(List.of());

		when(grupoRepository.findById(20)).thenReturn(Optional.of(grupo));
		when(miembroGrupoRepository.findAllByGrupo_Id(20)).thenReturn(List.of(mAna, mMikel));
		when(tareaRepository.findAllByFase_Grupo_Id(20)).thenReturn(List.of(tarea));
		when(logTareaRepository.findAllByTarea_Fase_Grupo_Id(20)).thenReturn(List.of());
		when(faseRepository.findAllByGrupo_IdOrderByOrdenAsc(20)).thenReturn(List.of(fase));

		when(retoRepository.findById(5)).thenReturn(Optional.of(reto));
		when(grupoRepository.findAllByReto_Id(5)).thenReturn(List.of());

		when(miembroGrupoRepository.existsByUsuario_Id(10)).thenReturn(false);
		when(tareaRepository.existsByUsuario_Id(10)).thenReturn(false);
		when(logTareaRepository.existsByUsuario_Id(10)).thenReturn(false);
		when(miembroGrupoRepository.existsByUsuario_Id(11)).thenReturn(false);
		when(tareaRepository.existsByUsuario_Id(11)).thenReturn(false);
		when(logTareaRepository.existsByUsuario_Id(11)).thenReturn(false);

		ResultadoCierrePeriodoDTO resultado = service.ejecutarCierrePeriodo(
				2,
				List.of(
						new AlumnoPromocionItemDTO(10, "FIN_CICLO", null),
						new AlumnoPromocionItemDTO(11, "FIN_CICLO", null)
				));

		verify(grupoRepository).delete(grupo);
		verify(retoRepository).delete(reto);
		verify(usuarioRepository).delete(ana);
		verify(usuarioRepository).delete(mikel);
		assertEquals(2, resultado.getEliminados());
		assertEquals(0, resultado.getDesactivados());
		assertEquals(1, resultado.getGruposPurgados());
		assertEquals(1, resultado.getRetosPurgados());
	}

	@Test
	void ejecutarCierrePeriodo_egresadoConRepetidorEnGrupoQuedaInactivoSinBorrarHistorial() {
		Curso segundoDaw = new Curso(2, "2º DAW", "2026/2027", true);
		Usuario ane = crearEstudiante(10, "Ane", segundoDaw, true);
		Usuario julen = crearEstudiante(11, "Julen", segundoDaw, true);

		Reto reto = new Reto(5, segundoDaw, "Reto 01", "Desc", EstadoReto.FINALIZADO);
		Grupo grupo = new Grupo(20, reto, "Equipo B", LocalDateTime.now());
		MiembroGrupo mAne = new MiembroGrupo(1, grupo, ane, RolEnGrupo.COLABORADOR);
		MiembroGrupo mJulen = new MiembroGrupo(2, grupo, julen, RolEnGrupo.COLABORADOR);

		when(cursoRepository.findById(2)).thenReturn(Optional.of(segundoDaw));
		when(usuarioRepository.findById(10)).thenReturn(Optional.of(ane));
		when(usuarioRepository.findById(11)).thenReturn(Optional.of(julen));

		when(miembroGrupoRepository.findAllByUsuario_Id(10)).thenReturn(List.of(mAne));
		when(tareaRepository.findAllByUsuario_Id(10)).thenReturn(List.of());
		when(logTareaRepository.findAllByUsuario_Id(10)).thenReturn(List.of());
		when(grupoRepository.findById(20)).thenReturn(Optional.of(grupo));
		when(miembroGrupoRepository.findAllByGrupo_Id(20)).thenReturn(List.of(mAne, mJulen));
		when(miembroGrupoRepository.existsByUsuario_Id(10)).thenReturn(true);

		ResultadoCierrePeriodoDTO resultado = service.ejecutarCierrePeriodo(
				2,
				List.of(
						new AlumnoPromocionItemDTO(10, "FIN_CICLO", null),
						new AlumnoPromocionItemDTO(11, "REPETIR", null)
				));

		assertFalse(ane.isActivo());
		assertNull(ane.getCurso());
		assertTrue(julen.isActivo());
		assertNull(julen.getCurso());
		verify(grupoRepository, never()).delete(any());
		verify(usuarioRepository, never()).delete(any());
		assertEquals(0, resultado.getEliminados());
		assertEquals(1, resultado.getDesactivados());
		assertEquals(1, resultado.getRepetidores());
	}

	@Test
	void ejecutarCierrePeriodo_alEgresarRepetidorEliminaRecursivamenteCompanerosInactivosPrevios() {
		Curso segundoDawAntiguo = new Curso(2, "2º DAW", "2026/2027", true);
		Curso segundoDawNuevo = new Curso(3, "2º DAW", "2027/2028", true);
		Usuario aneInactiva = crearEstudiante(10, "Ane", segundoDawAntiguo, false);
		Usuario julenRepetidor = crearEstudiante(11, "Julen", segundoDawNuevo, true);

		Reto retoAntiguo = new Reto(5, segundoDawAntiguo, "Reto 01", "Desc", EstadoReto.FINALIZADO);
		Grupo grupoAntiguo = new Grupo(20, retoAntiguo, "Equipo B", LocalDateTime.now());
		MiembroGrupo mAne = new MiembroGrupo(1, grupoAntiguo, aneInactiva, RolEnGrupo.COLABORADOR);
		MiembroGrupo mJulen = new MiembroGrupo(2, grupoAntiguo, julenRepetidor, RolEnGrupo.COLABORADOR);

		when(cursoRepository.findById(3)).thenReturn(Optional.of(segundoDawNuevo));
		when(usuarioRepository.findById(11)).thenReturn(Optional.of(julenRepetidor));
		when(usuarioRepository.findById(10)).thenReturn(Optional.of(aneInactiva));

		when(miembroGrupoRepository.findAllByUsuario_Id(11)).thenReturn(List.of(mJulen));
		when(tareaRepository.findAllByUsuario_Id(11)).thenReturn(List.of());
		when(logTareaRepository.findAllByUsuario_Id(11)).thenReturn(List.of());
		when(miembroGrupoRepository.findAllByUsuario_Id(10)).thenReturn(List.of());
		when(tareaRepository.findAllByUsuario_Id(10)).thenReturn(List.of());
		when(logTareaRepository.findAllByUsuario_Id(10)).thenReturn(List.of());

		when(grupoRepository.findById(20)).thenReturn(Optional.of(grupoAntiguo));
		when(miembroGrupoRepository.findAllByGrupo_Id(20)).thenReturn(List.of(mAne, mJulen));
		when(tareaRepository.findAllByFase_Grupo_Id(20)).thenReturn(List.of());
		when(logTareaRepository.findAllByTarea_Fase_Grupo_Id(20)).thenReturn(List.of());
		when(faseRepository.findAllByGrupo_IdOrderByOrdenAsc(20)).thenReturn(List.of());

		when(retoRepository.findById(5)).thenReturn(Optional.of(retoAntiguo));
		when(grupoRepository.findAllByReto_Id(5)).thenReturn(List.of());

		when(miembroGrupoRepository.existsByUsuario_Id(11)).thenReturn(false);
		when(tareaRepository.existsByUsuario_Id(11)).thenReturn(false);
		when(logTareaRepository.existsByUsuario_Id(11)).thenReturn(false);
		when(miembroGrupoRepository.existsByUsuario_Id(10)).thenReturn(false);
		when(tareaRepository.existsByUsuario_Id(10)).thenReturn(false);
		when(logTareaRepository.existsByUsuario_Id(10)).thenReturn(false);

		ResultadoCierrePeriodoDTO resultado = service.ejecutarCierrePeriodo(
				3,
				List.of(new AlumnoPromocionItemDTO(11, "FIN_CICLO", null)));

		verify(grupoRepository).delete(grupoAntiguo);
		verify(retoRepository).delete(retoAntiguo);
		verify(usuarioRepository).delete(julenRepetidor);
		verify(usuarioRepository).delete(aneInactiva);
		assertEquals(2, resultado.getEliminados());
		assertEquals(0, resultado.getDesactivados());
		assertNotNull(resultado);
	}

	private Usuario crearEstudiante(Integer id, String nombre, Curso curso, boolean activo) {
		Usuario u = new Usuario();
		u.setId(id);
		u.setNombre(nombre);
		u.setCorreo(nombre.toLowerCase() + "@zabalburu.org");
		u.setContrasena("hash");
		u.setCurso(curso);
		u.setRolSistema(RolSistema.ESTUDIANTE);
		u.setActivo(activo);
		return u;
	}
}
