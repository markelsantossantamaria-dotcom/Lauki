package org.zabalburu.lauki.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.zabalburu.lauki.config.SecurityConfig;
import org.zabalburu.lauki.domain.enums.EstadoTarea;
import org.zabalburu.lauki.dto.request.CambiarEstadoTareaRequest;
import org.zabalburu.lauki.dto.request.CrearTareaRequest;
import org.zabalburu.lauki.dto.response.TareaResponse;
import org.zabalburu.lauki.exception.TareaSinResponsableException;
import org.zabalburu.lauki.service.EquipoFaseService;
import org.zabalburu.lauki.service.KanbanTareaService;

@WebMvcTest({TableroController.class, TareaApiController.class})
@Import(SecurityConfig.class)
class TableroControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private EquipoFaseService equipoFaseService;

	@MockBean
	private KanbanTareaService kanbanTareaService;

	@Test
	@WithMockUser(username = "admin@zabalburu.org", roles = "ADMINISTRADOR")
	void inicioDeniegaAccesoAAdministrador() throws Exception {
		mockMvc.perform(get("/estudiante/inicio"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void crearTareaRedirigeAlTablero() throws Exception {
		mockMvc.perform(post("/estudiante/tareas/crear")
						.with(csrf())
						.param("titulo", "Maquetar login")
						.param("descripcion", "Vista inicial")
						.param("faseId", "1"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/estudiante/tablero"))
				.andExpect(flash().attributeExists("toastExito"));

		verify(kanbanTareaService).crearTarea(eq("mikel@zabalburu.org"), any(CrearTareaRequest.class));
	}

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void moverTareaDevuelveJsonConNuevoEstado() throws Exception {
		TareaResponse respuesta = new TareaResponse(
				5, "Maquetar login", "Vista inicial", EstadoTarea.EN_PROGRESO,
				1, "Desarrollo", 2, 3, "M",
				LocalDateTime.now(), LocalDateTime.now(), null, null,
				null, 0L, List.of());

		when(kanbanTareaService.cambiarEstado(eq("mikel@zabalburu.org"), eq(5), any(CambiarEstadoTareaRequest.class)))
				.thenReturn(respuesta);

		mockMvc.perform(post("/estudiante/tareas/5/mover")
						.with(csrf())
						.contentType(MediaType.APPLICATION_FORM_URLENCODED)
						.param("estado", "EN_PROGRESO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(5))
				.andExpect(jsonPath("$.estado").value("EN_PROGRESO"));
	}

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void moverTareaSinResponsableDevuelveBadRequest() throws Exception {
		when(kanbanTareaService.cambiarEstado(eq("mikel@zabalburu.org"), eq(5), any(CambiarEstadoTareaRequest.class)))
				.thenThrow(new TareaSinResponsableException(5));

		mockMvc.perform(post("/estudiante/tareas/5/mover")
						.with(csrf())
						.contentType(MediaType.APPLICATION_FORM_URLENCODED)
						.param("estado", "EN_PROGRESO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.codigo").value(400))
				.andExpect(jsonPath("$.mensaje").isNotEmpty());
	}
}
