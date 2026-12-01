package org.zabalburu.lauki.controller;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.repository.UsuarioRepository;

@ControllerAdvice
public class UsuarioActualAdvice {

	private final ObjectProvider<UsuarioRepository> usuarioRepositoryProvider;

	@Autowired
	public UsuarioActualAdvice(ObjectProvider<UsuarioRepository> usuarioRepositoryProvider) {
		this.usuarioRepositoryProvider = usuarioRepositoryProvider;
	}

	@ModelAttribute
	public void agregarDatosUsuarioActual(Authentication authentication, Model model) {
		if (authentication == null
				|| !authentication.isAuthenticated()
				|| authentication instanceof AnonymousAuthenticationToken) {
			return;
		}

		String correo = authentication.getName();
		UsuarioRepository usuarioRepository = usuarioRepositoryProvider.getIfAvailable();

		String nombre = correo;
		Integer usuarioId = null;
		String fotoUrl = null;

		if (usuarioRepository != null && correo != null && !correo.isBlank()) {
			Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo.trim()).orElse(null);
			if (usuario != null) {
				usuarioId = usuario.getId();
				if (usuario.getNombre() != null && !usuario.getNombre().isBlank()) {
					nombre = usuario.getNombre().trim();
				}
				fotoUrl = usuario.obtenerUrlFotoPerfil();
			}
		}

		model.addAttribute("usuarioActualId", usuarioId);
		model.addAttribute("usuarioActualNombre", nombre);
		model.addAttribute("usuarioActualIniciales", calcularIniciales(nombre));
		model.addAttribute("usuarioActualFotoUrl", fotoUrl);
	}

	private String calcularIniciales(String nombre) {
		if (nombre == null || nombre.isBlank()) {
			return "";
		}
		String[] partes = nombre.trim().split("\\s+");
		if (partes.length >= 2) {
			return ("" + partes[0].charAt(0) + partes[1].charAt(0)).toUpperCase();
		}
		String limpio = partes[0];
		return (limpio.length() >= 2 ? limpio.substring(0, 2) : limpio).toUpperCase();
	}
}
