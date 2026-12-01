package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
class PerfilFotoTest {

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
	void actualizarFotoPerfil_guardaYReemplazaFotoUnicaPorUsuario() {
		Usuario usuario = crearUsuario(5, "ana@zabalburu.org");
		byte[] pngValido = new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2 };
		byte[] jpgValido = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 3, 4 };

		when(usuarioRepository.findByCorreoIgnoreCase("ana@zabalburu.org")).thenReturn(Optional.of(usuario));
		when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

		Usuario trasPrimera = service.actualizarFotoPerfil("ana@zabalburu.org", pngValido, "image/png");
		assertTrue(trasPrimera.tieneFotoPerfil());
		assertEquals("image/png", trasPrimera.getFotoPerfilTipo());
		assertArrayEquals(pngValido, trasPrimera.getFotoPerfil());
		assertNotNull(trasPrimera.obtenerUrlFotoPerfil());
		assertTrue(trasPrimera.obtenerUrlFotoPerfil().startsWith("/usuarios/5/foto?v="));

		Usuario trasSegunda = service.actualizarFotoPerfil("ana@zabalburu.org", jpgValido, "image/jpeg");
		assertEquals("image/jpeg", trasSegunda.getFotoPerfilTipo());
		assertArrayEquals(jpgValido, trasSegunda.getFotoPerfil());
	}

	@Test
	void actualizarFotoPerfil_rechazaFormatoOFirmaInvalida() {
		byte[] textoFalso = "no es una imagen".getBytes();
		byte[] gifValido = new byte[] { 'G', 'I', 'F', '8', '9', 'a', 1, 2 };

		assertThrows(ReglaNegocioException.class, () ->
				service.actualizarFotoPerfil("ana@zabalburu.org", textoFalso, "image/png"));
		assertThrows(ReglaNegocioException.class, () ->
				service.actualizarFotoPerfil("ana@zabalburu.org", textoFalso, "image/svg+xml"));
		assertThrows(ReglaNegocioException.class, () ->
				service.actualizarFotoPerfil("ana@zabalburu.org", gifValido, "image/gif"));
	}

	@Test
	void actualizarFotoPerfil_rechazaTamanoSuperiorA2MB() {
		byte[] grande = new byte[2 * 1024 * 1024 + 1];
		grande[0] = (byte) 0x89;
		grande[1] = 0x50;
		grande[2] = 0x4E;
		grande[3] = 0x47;

		assertThrows(ReglaNegocioException.class, () ->
				service.actualizarFotoPerfil("ana@zabalburu.org", grande, "image/png"));
	}

	@Test
	void eliminarFotoPerfil_limpiaLosCamposDeFoto() {
		Usuario usuario = crearUsuario(5, "ana@zabalburu.org");
		usuario.setFotoPerfil(new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47, 1, 2, 3, 4 });
		usuario.setFotoPerfilTipo("image/png");
		usuario.setFotoPerfilVersion(12345L);

		when(usuarioRepository.findByCorreoIgnoreCase("ana@zabalburu.org")).thenReturn(Optional.of(usuario));
		when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

		Usuario actualizado = service.eliminarFotoPerfil("ana@zabalburu.org");

		assertFalse(actualizado.tieneFotoPerfil());
		assertNull(actualizado.getFotoPerfil());
		assertNull(actualizado.getFotoPerfilTipo());
		assertNull(actualizado.getFotoPerfilVersion());
		assertNull(actualizado.obtenerUrlFotoPerfil());
		verify(usuarioRepository).save(usuario);
	}

	private Usuario crearUsuario(Integer id, String correo) {
		Usuario u = new Usuario();
		u.setId(id);
		u.setNombre("Ana");
		u.setCorreo(correo);
		u.setContrasena("hash");
		u.setRolSistema(RolSistema.ESTUDIANTE);
		u.setActivo(true);
		return u;
	}
}
