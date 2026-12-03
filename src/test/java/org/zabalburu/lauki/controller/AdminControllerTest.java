package org.zabalburu.lauki.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.zabalburu.lauki.config.SecurityConfig;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Fase;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.EstadoTarea;
import org.zabalburu.lauki.dto.response.TareaResponse;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
import org.zabalburu.lauki.exception.RetoActivoExistenteEnCursoException;
import org.zabalburu.lauki.service.AdminCursoUsuarioService;
import org.zabalburu.lauki.service.AdminGrupoRetoService;
import org.zabalburu.lauki.service.PromocionPeriodoService;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
class AdminControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private AdminCursoUsuarioService adminCursoUsuarioService;

	@MockBean
	private AdminGrupoRetoService adminGrupoRetoService;

	@MockBean
	private PromocionPeriodoService promocionPeriodoService;

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void panelDeniegaAccesoAEstudiante() throws Exception {
		mockMvc.perform(get("/admin/panel"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "admin@zabalburu.org", roles = "ADMINISTRADOR")
	void panelMuestraVistaParaAdministrador() throws Exception {
		when(adminCursoUsuarioService.listarTodosLosCursosActivos()).thenReturn(List.of(new Curso(1, "2º DAW", "2026/2027", true)));
		when(adminCursoUsuarioService.listarTodosLosUsuarios()).thenReturn(List.of());
		when(adminGrupoRetoService.listarTodosLosGrupos()).thenReturn(List.of());
		when(adminGrupoRetoService.listarTodosLosRetos()).thenReturn(List.of());

		mockMvc.perform(get("/admin/panel"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/panel"))
				.andExpect(model().attribute("totalCursos", 1));
	}

	@Test
	@WithMockUser(username = "admin@zabalburu.org", roles = "ADMINISTRADOR")
	void crearCursoRedirigeConMensajeDeExito() throws Exception {
		mockMvc.perform(post("/admin/cursos")
						.with(csrf())
						.param("nombre", "1º DAW")
						.param("periodoAcademico", "2026/2027"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/cursos"))
				.andExpect(flash().attributeExists("exito"));

		verify(adminCursoUsuarioService).crearCurso("1º DAW", "2026/2027");
	}

	@Test
	@WithMockUser(username = "admin@zabalburu.org", roles = "ADMINISTRADOR")
	void activarRetoMuestraErrorSiYaHayOtroActivo() throws Exception {
		when(adminGrupoRetoService.activarReto(2))
				.thenThrow(new RetoActivoExistenteEnCursoException("2º DAW", "Reto 01"));

		mockMvc.perform(post("/admin/retos/2/activar").with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/retos"))
				.andExpect(flash().attributeExists("error"));
	}

	@Test
	@WithMockUser(username = "admin@zabalburu.org", roles = "ADMINISTRADOR")
	void mostrarPromocionCargaVistaDeCierre() throws Exception {
		Curso curso = new Curso(1, "1º DAW", "2026/2027", true);
		when(promocionPeriodoService.listarCursosActivos()).thenReturn(List.of(curso));
		when(promocionPeriodoService.esCursoTerminal(curso)).thenReturn(false);
		when(promocionPeriodoService.sugerirCursoSiguiente(curso, List.of(curso))).thenReturn(null);
		when(promocionPeriodoService.formatearEtiquetaCursoSuperior(curso)).thenReturn("2º DAW (2027/2028)");
		when(promocionPeriodoService.listarAlumnosActivosPorCurso(1)).thenReturn(List.of());

		mockMvc.perform(get("/admin/promocion"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/promocion"))
				.andExpect(model().attribute("esTerminal", false));
	}

	@Test
	@WithMockUser(username = "admin@zabalburu.org", roles = "ADMINISTRADOR")
	void verTableroGrupoMuestraVistaSoloLecturaConFiltroFasesSinNuevaTarea() throws Exception {
		Curso curso = new Curso(1, "2º DAW", "2026/2027", true);
		Reto reto = new Reto(10, curso, "Reto 04: Implementación", "", EstadoReto.ACTIVO);
		Grupo grupo = new Grupo(3, reto, "Equipo 3", LocalDateTime.now());
		Fase fase = new Fase(1, grupo, "Análisis y Diseño", 1);
		TareaResponse tarea = new TareaResponse(
				50, "Diseñar API", "Detalle", EstadoTarea.EN_PROGRESO,
				1, "Análisis y Diseño", 1, null, null,
				LocalDateTime.now(), null, null, null, null, 0L, List.of());

		when(adminGrupoRetoService.obtenerGrupoPorId(3)).thenReturn(grupo);
		when(adminGrupoRetoService.listarFasesPorGrupo(3)).thenReturn(List.of(fase));
		when(adminGrupoRetoService.listarMiembrosPorGrupo(3)).thenReturn(List.of());
		when(adminGrupoRetoService.listarTareasPorGrupo(3)).thenReturn(List.of(tarea));

		mockMvc.perform(get("/admin/grupos/3/tablero"))
				.andExpect(status().isOk())
				.andExpect(view().name("admin/tablero-supervision"))
				.andExpect(model().attribute("seccionActiva", "grupos"))
				.andExpect(content().string(containsString("data-board-phase-filter")))
				.andExpect(content().string(containsString("data-board-readonly=\"true\"")))
				.andExpect(content().string(containsString("Diseñar API")))
				.andExpect(content().string(not(containsString("Nueva Tarea"))))
				.andExpect(content().string(not(containsString("draggable=\"true\""))));
	}

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void verTableroGrupoDeniegaAccesoAEstudiante() throws Exception {
		mockMvc.perform(get("/admin/grupos/3/tablero"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "admin@zabalburu.org", roles = "ADMINISTRADOR")
	void verTableroGrupoRedirigeSiGrupoNoExiste() throws Exception {
		when(adminGrupoRetoService.obtenerGrupoPorId(999))
				.thenThrow(new RecursoNoEncontradoException(Grupo.class, 999));

		mockMvc.perform(get("/admin/grupos/999/tablero"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/grupos"))
				.andExpect(flash().attributeExists("error"));
	}
}
