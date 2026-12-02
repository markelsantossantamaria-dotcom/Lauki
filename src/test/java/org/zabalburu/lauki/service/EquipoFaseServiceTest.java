package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Fase;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.RolEnGrupo;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.mapper.FaseMapper;
import org.zabalburu.lauki.repository.FaseRepository;
import org.zabalburu.lauki.repository.MiembroGrupoRepository;
import org.zabalburu.lauki.repository.TareaRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class EquipoFaseServiceTest {

	@Mock
	private MiembroGrupoRepository miembroGrupoRepository;

	@Mock
	private FaseRepository faseRepository;

	@Mock
	private TareaRepository tareaRepository;

	@Mock
	private UsuarioRepository usuarioRepository;

	@Spy
	private FaseMapper faseMapper = new FaseMapper();

	@InjectMocks
	private EquipoFaseService service;

	private Usuario alumno;
	private Grupo grupo;
	private MiembroGrupo miembro;

	@BeforeEach
	void setUp() {
		Curso curso = new Curso(1, "2º DAW", "2026/2027", true);
		Reto reto = new Reto(5, curso, "Reto 01", "", EstadoReto.ACTIVO);
		grupo = new Grupo(10, reto, "Equipo 1", LocalDateTime.now());
		alumno = new Usuario(2, curso, "Iker Sanz", "iker@zabalburu.org", "hash", RolSistema.ESTUDIANTE, true);
		miembro = new MiembroGrupo(1, grupo, alumno, RolEnGrupo.COLABORADOR);
	}

	@Test
	void crearFaseGuardaNuevaFase() {
		when(miembroGrupoRepository.findFirstByUsuario_IdAndGrupo_Reto_EstadoReto(2, EstadoReto.ACTIVO))
				.thenReturn(Optional.of(miembro));
		when(miembroGrupoRepository.existsByUsuario_IdAndGrupo_Id(2, 10)).thenReturn(true);
		when(faseRepository.existsByNombreFaseAndGrupo_Id("Documentación", 10)).thenReturn(false);
		when(faseRepository.findAllByGrupo_IdOrderByOrdenAsc(10)).thenReturn(List.of());
		when(faseRepository.save(any(Fase.class))).thenAnswer(inv -> inv.getArgument(0));

		Fase creada = service.crearFase(2, "Documentación", 4);

		assertEquals("Documentación", creada.getNombreFase());
		assertEquals(4, creada.getOrden());
		assertEquals(grupo, creada.getGrupo());
	}

	@Test
	void crearFaseFallaSiNombreYaExiste() {
		Fase existente = new Fase(1, grupo, "Desarrollo", 2);
		when(miembroGrupoRepository.findFirstByUsuario_IdAndGrupo_Reto_EstadoReto(2, EstadoReto.ACTIVO))
				.thenReturn(Optional.of(miembro));
		when(miembroGrupoRepository.existsByUsuario_IdAndGrupo_Id(2, 10)).thenReturn(true);
		when(faseRepository.existsByNombreFaseAndGrupo_Id("desarrollo", 10)).thenReturn(false);
		when(faseRepository.findAllByGrupo_IdOrderByOrdenAsc(10)).thenReturn(List.of(existente));

		assertThrows(ReglaNegocioException.class, () -> service.crearFase(2, "desarrollo", 4));
		verify(faseRepository, never()).save(any());
	}

	@Test
	void eliminarFaseFallaSiTieneTareas() {
		Fase fase = new Fase(7, grupo, "Desarrollo", 2);
		when(miembroGrupoRepository.findFirstByUsuario_IdAndGrupo_Reto_EstadoReto(2, EstadoReto.ACTIVO))
				.thenReturn(Optional.of(miembro));
		when(miembroGrupoRepository.existsByUsuario_IdAndGrupo_Id(2, 10)).thenReturn(true);
		when(faseRepository.findByIdAndGrupo_Id(7, 10)).thenReturn(Optional.of(fase));
		when(tareaRepository.existsByFase_Id(7)).thenReturn(true);

		assertThrows(ReglaNegocioException.class, () -> service.eliminarFase(2, 7));
		verify(faseRepository, never()).delete(any());
	}

	@Test
	void asignarRolActualizaRolDelMiembro() {
		when(miembroGrupoRepository.findFirstByUsuario_IdAndGrupo_Reto_EstadoReto(2, EstadoReto.ACTIVO))
				.thenReturn(Optional.of(miembro));
		when(miembroGrupoRepository.existsByUsuario_IdAndGrupo_Id(2, 10)).thenReturn(true);
		when(miembroGrupoRepository.findByUsuario_IdAndGrupo_Id(2, 10)).thenReturn(Optional.of(miembro));

		service.asignarRol(2, 2, RolEnGrupo.GESTOR);

		assertEquals(RolEnGrupo.GESTOR, miembro.getRolEnGrupo());
		verify(miembroGrupoRepository).save(miembro);
	}
}
