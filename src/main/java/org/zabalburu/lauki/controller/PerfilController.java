package org.zabalburu.lauki.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
import org.zabalburu.lauki.exception.ReglaNegocioException;
import org.zabalburu.lauki.service.AdminCursoUsuarioService;

@Controller
public class PerfilController {

	private final AdminCursoUsuarioService adminCursoUsuarioService;

	@Autowired
	public PerfilController(AdminCursoUsuarioService adminCursoUsuarioService) {
		this.adminCursoUsuarioService = adminCursoUsuarioService;
	}

	@PostMapping("/perfil/cambiar-contrasena")
	@ResponseBody
	public ResponseEntity<Map<String, Object>> cambiarContrasena(
			Authentication authentication,
			@RequestParam String contrasenaActual,
			@RequestParam String nuevaContrasena,
			@RequestParam String confirmarContrasena) {
		if (authentication == null || !authentication.isAuthenticated()) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(Map.of("ok", false, "error", "Sesión no válida."));
		}

		try {
			adminCursoUsuarioService.cambiarContrasenaPropia(
					authentication.getName(),
					contrasenaActual,
					nuevaContrasena,
					confirmarContrasena);
			return ResponseEntity.ok(Map.of(
					"ok", true,
					"mensaje", "Contraseña actualizada correctamente."));
		} catch (ReglaNegocioException | RecursoNoEncontradoException e) {
			return ResponseEntity.badRequest().body(Map.of(
					"ok", false,
					"error", e.getMessage()));
		}
	}

	@PostMapping("/perfil/foto")
	@ResponseBody
	public ResponseEntity<Map<String, Object>> actualizarFotoPerfil(
			Authentication authentication,
			@RequestParam("foto") MultipartFile foto) {
		if (authentication == null || !authentication.isAuthenticated()) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(Map.of("ok", false, "error", "Sesión no válida."));
		}

		try {
			Usuario actualizado = adminCursoUsuarioService.actualizarFotoPerfil(
					authentication.getName(),
					foto != null ? foto.getBytes() : null,
					foto != null ? foto.getContentType() : null);
			Map<String, Object> respuesta = new HashMap<>();
			respuesta.put("ok", true);
			respuesta.put("usuarioId", actualizado.getId());
			respuesta.put("fotoUrl", actualizado.obtenerUrlFotoPerfil());
			respuesta.put("mensaje", "Foto de perfil actualizada correctamente.");
			return ResponseEntity.ok(respuesta);
		} catch (ReglaNegocioException | RecursoNoEncontradoException e) {
			return ResponseEntity.badRequest().body(Map.of(
					"ok", false,
					"error", e.getMessage()));
		} catch (IOException e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
					"ok", false,
					"error", "No se pudo leer el archivo de imagen."));
		}
	}

	@PostMapping("/perfil/foto/eliminar")
	@ResponseBody
	public ResponseEntity<Map<String, Object>> eliminarFotoPerfil(Authentication authentication) {
		if (authentication == null || !authentication.isAuthenticated()) {
			return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
					.body(Map.of("ok", false, "error", "Sesión no válida."));
		}

		try {
			Usuario actualizado = adminCursoUsuarioService.eliminarFotoPerfil(authentication.getName());
			Map<String, Object> respuesta = new HashMap<>();
			respuesta.put("ok", true);
			respuesta.put("usuarioId", actualizado.getId());
			respuesta.put("fotoUrl", null);
			respuesta.put("mensaje", "Foto de perfil eliminada.");
			return ResponseEntity.ok(respuesta);
		} catch (RecursoNoEncontradoException e) {
			return ResponseEntity.badRequest().body(Map.of(
					"ok", false,
					"error", e.getMessage()));
		}
	}

	@GetMapping("/usuarios/{id}/foto")
	public ResponseEntity<byte[]> obtenerFotoPerfil(@PathVariable Integer id) {
		return adminCursoUsuarioService.obtenerFotoPerfil(id)
				.map(foto -> ResponseEntity.ok()
						.contentType(MediaType.parseMediaType(foto.contentType()))
						.cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePrivate())
						.header("X-Content-Type-Options", "nosniff")
						.body(foto.datos()))
				.orElseGet(() -> ResponseEntity.notFound().build());
	}
}
