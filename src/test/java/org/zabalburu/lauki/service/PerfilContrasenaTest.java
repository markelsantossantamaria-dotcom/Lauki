package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.mapper.UsuarioMapper;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class PerfilContrasenaTest {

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
	void cambiarContrasenaPropia_actualizaCuandoActualEsCorrectaYNuevaCoincide() {
		Usuario usuario = crearUsuario("admin@zabalburu.org", "$2a$hashActual");
		when(usuarioRepository.findByCorreoIgnoreCase("admin@zabalburu.org")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches("admin123", "$2a$hashActual")).thenReturn(true);
		when(passwordEncoder.matches("nuevaClave2026", "$2a$hashActual")).thenReturn(false);
		when(passwordEncoder.encode("nuevaClave2026")).thenReturn("$2a$hashNueva");

		service.cambiarContrasenaPropia("admin@zabalburu.org", "admin123", "nuevaClave2026", "nuevaClave2026");

		assertEquals("$2a$hashNueva", usuario.getContrasena());
		verify(usuarioRepository).save(usuario);
	}

	@Test
	void cambiarContrasenaPropia_rechazaCuandoContrasenaActualEsIncorrecta() {
		Usuario usuario = crearUsuario("admin@zabalburu.org", "$2a$hashActual");
		when(usuarioRepository.findByCorreoIgnoreCase("admin@zabalburu.org")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches("incorrecta", "$2a$hashActual")).thenReturn(false);

		assertThrows(ReglaNegocioException.class, () ->
				service.cambiarContrasenaPropia("admin@zabalburu.org", "incorrecta", "nuevaClave2026", "nuevaClave2026"));

		verify(usuarioRepository, never()).save(usuario);
	}

	@Test
	void cambiarContrasenaPropia_rechazaCuandoNuevasNoCoinciden() {
		Usuario usuario = crearUsuario("admin@zabalburu.org", "$2a$hashActual");
		when(usuarioRepository.findByCorreoIgnoreCase("admin@zabalburu.org")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches("admin123", "$2a$hashActual")).thenReturn(true);

		assertThrows(ReglaNegocioException.class, () ->
				service.cambiarContrasenaPropia("admin@zabalburu.org", "admin123", "nuevaClave2026", "otraClave2026"));

		verify(usuarioRepository, never()).save(usuario);
	}

	@Test
	void cambiarContrasenaPropia_rechazaCuandoNuevaEsIgualALaActual() {
		Usuario usuario = crearUsuario("admin@zabalburu.org", "$2a$hashActual");
		when(usuarioRepository.findByCorreoIgnoreCase("admin@zabalburu.org")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches("admin123", "$2a$hashActual")).thenReturn(true);

		assertThrows(ReglaNegocioException.class, () ->
				service.cambiarContrasenaPropia("admin@zabalburu.org", "admin123", "admin123", "admin123"));

		verify(usuarioRepository, never()).save(usuario);
	}

	private Usuario crearUsuario(String correo, String hash) {
		Usuario u = new Usuario();
		u.setId(1);
		u.setNombre("Admin");
		u.setCorreo(correo);
		u.setContrasena(hash);
		u.setRolSistema(RolSistema.ADMINISTRADOR);
		u.setActivo(true);
		return u;
	}
}
