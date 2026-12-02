package org.zabalburu.lauki.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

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
}
