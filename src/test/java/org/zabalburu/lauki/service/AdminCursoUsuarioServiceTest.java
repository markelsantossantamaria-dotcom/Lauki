package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.dto.request.CrearUsuarioRequest;
import org.zabalburu.lauki.exception.RecursoDuplicadoException;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.mapper.UsuarioMapper;
import org.zabalburu.lauki.repository.CursoRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class AdminCursoUsuarioServiceTest {

	@Mock
	private UsuarioRepository usuarioRepository;

	@Mock
	private CursoRepository cursoRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Spy
	private UsuarioMapper usuarioMapper = new UsuarioMapper();

	@InjectMocks
	private AdminCursoUsuarioService service;

	@Test
	void crearUsuarioGuardaContrasenaCifrada() {
		Curso curso = new Curso(1, "2º DAW", "2026/2027", true);
		CrearUsuarioRequest request = new CrearUsuarioRequest(
				1, "Mikel Agirre", "mikel@zabalburu.org", "clave123", RolSistema.ESTUDIANTE);

		when(usuarioRepository.existsByCorreo("mikel@zabalburu.org")).thenReturn(false);
		when(cursoRepository.findById(1)).thenReturn(Optional.of(curso));
		when(passwordEncoder.encode("clave123")).thenReturn("$2a$10$hashDePrueba");
		when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

		Usuario guardado = service.crearUsuario(request);

		assertEquals("Mikel Agirre", guardado.getNombre());
		assertEquals("$2a$10$hashDePrueba", guardado.getContrasena());
		assertEquals(curso, guardado.getCurso());
	}

	@Test
	void crearUsuarioFallaSiCorreoYaExiste() {
		CrearUsuarioRequest request = new CrearUsuarioRequest(
				null, "Ane Lopez", "ane@zabalburu.org", "clave123", RolSistema.ADMINISTRADOR);
		when(usuarioRepository.existsByCorreo("ane@zabalburu.org")).thenReturn(true);

		assertThrows(RecursoDuplicadoException.class, () -> service.crearUsuario(request));
		verify(usuarioRepository, never()).save(any());
	}

	@Test
	void cambiarEstadoUsuarioAlternaActivo() {
		Usuario usuario = new Usuario(5, null, "Jon Bilbao", "jon@zabalburu.org", "hash", RolSistema.ESTUDIANTE, true);
		when(usuarioRepository.findById(5)).thenReturn(Optional.of(usuario));

		service.cambiarEstadoUsuario(5);

		assertFalse(usuario.isActivo());
		verify(usuarioRepository).save(usuario);
	}

	@Test
	void cambiarContrasenaPropiaActualizaClaveYRechazaActualIncorrecta() {
		Usuario usuario = new Usuario(3, null, "Laura Ruiz", "laura@zabalburu.org", "hashActual", RolSistema.ESTUDIANTE, true);
		when(usuarioRepository.findByCorreoIgnoreCase("laura@zabalburu.org")).thenReturn(Optional.of(usuario));
		when(passwordEncoder.matches("malClave", "hashActual")).thenReturn(false);

		assertThrows(ReglaNegocioException.class, () ->
				service.cambiarContrasenaPropia("laura@zabalburu.org", "malClave", "nueva123", "nueva123"));

		when(passwordEncoder.matches("actual123", "hashActual")).thenReturn(true);
		when(passwordEncoder.matches("nueva123", "hashActual")).thenReturn(false);
		when(passwordEncoder.encode("nueva123")).thenReturn("hashNuevo");

		service.cambiarContrasenaPropia("laura@zabalburu.org", "actual123", "nueva123", "nueva123");

		assertEquals("hashNuevo", usuario.getContrasena());
		verify(usuarioRepository).save(usuario);
	}
}
