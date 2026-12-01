package org.zabalburu.lauki.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.repository.UsuarioRepository;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public DataInitializer(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) throws Exception {
        cifrarContrasenasPendientes();

        String correoAdmin = "admin@zabalburu.org";

        if (!usuarioRepository.existsByCorreo(correoAdmin)) {
            Usuario admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setCorreo(correoAdmin);
            admin.setContrasena(passwordEncoder.encode("admin123")); 
            admin.setRolSistema(RolSistema.ADMINISTRADOR);
            admin.setActivo(true);

            usuarioRepository.save(admin);
        }
        
        String correoEstudiante = "estudiante@zabalburu.org";

        if (!usuarioRepository.existsByCorreo(correoEstudiante)) {
            Usuario estudiante = new Usuario();
            estudiante.setNombre("Estudiante");
            estudiante.setCorreo(correoEstudiante);
            estudiante.setContrasena(passwordEncoder.encode("estudiante123"));
            estudiante.setRolSistema(RolSistema.ESTUDIANTE);
            estudiante.setActivo(true);

            usuarioRepository.save(estudiante);
        }
    }

    private void cifrarContrasenasPendientes() {
        List<Usuario> usuarios = usuarioRepository.findAll();
        for (Usuario usuario : usuarios) {
            String contrasena = usuario.getContrasena();
            if (contrasena != null && !contrasena.isBlank() && !esHashBCrypt(contrasena)) {
                usuario.setContrasena(passwordEncoder.encode(contrasena));
                usuarioRepository.save(usuario);
            }
        }
    }

    private boolean esHashBCrypt(String valor) {
        return valor.matches("^\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}$");
    }

}
