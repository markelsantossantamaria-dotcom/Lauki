package org.zabalburu.lauki.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.zabalburu.lauki.config.SecurityConfig;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.service.AdminCursoUsuarioService;

@WebMvcTest(PerfilController.class)
@Import(SecurityConfig.class)
class PerfilControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockBean
	private AdminCursoUsuarioService adminCursoUsuarioService;

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void cambiarContrasenaDevuelveOk() throws Exception {
		mockMvc.perform(post("/perfil/cambiar-contrasena")
						.with(csrf())
						.param("contrasenaActual", "actual123")
						.param("nuevaContrasena", "nueva123")
						.param("confirmarContrasena", "nueva123"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.ok").value(true));

		verify(adminCursoUsuarioService)
				.cambiarContrasenaPropia("mikel@zabalburu.org", "actual123", "nueva123", "nueva123");
	}

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void cambiarContrasenaDevuelveBadRequestSiFallaValidacion() throws Exception {
		doThrow(new ReglaNegocioException("La contraseña actual no es correcta."))
				.when(adminCursoUsuarioService)
				.cambiarContrasenaPropia("mikel@zabalburu.org", "mal123", "nueva123", "nueva123");

		mockMvc.perform(post("/perfil/cambiar-contrasena")
						.with(csrf())
						.param("contrasenaActual", "mal123")
						.param("nuevaContrasena", "nueva123")
						.param("confirmarContrasena", "nueva123"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.ok").value(false))
				.andExpect(jsonPath("$.error").value("La contraseña actual no es correcta."));
	}

	@Test
	@WithMockUser(username = "mikel@zabalburu.org", roles = "ESTUDIANTE")
	void obtenerFotoDevuelveNotFoundSiNoExiste() throws Exception {
		when(adminCursoUsuarioService.obtenerFotoPerfil(99)).thenReturn(Optional.empty());

		mockMvc.perform(get("/usuarios/99/foto"))
				.andExpect(status().isNotFound());
	}
}
