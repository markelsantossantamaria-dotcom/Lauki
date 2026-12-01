package org.zabalburu.lauki.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.zabalburu.lauki.domain.Curso;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.exception.FormatoPeriodoInvalidoException;
import org.zabalburu.lauki.exception.RecursoDuplicadoException;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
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

    @Mock
    private UsuarioMapper usuarioMapper;

    private AdminCursoUsuarioService service;

    @BeforeEach
    void setUp() {
        service = new AdminCursoUsuarioService(usuarioRepository, cursoRepository, passwordEncoder, usuarioMapper);
    }

    @Test
    void crearCurso_conDatosValidos_guardaCorrectamente() {
        when(cursoRepository.existsByNombreAndPeriodoAcademico("1º DAW", "2026/2027")).thenReturn(false);
        when(cursoRepository.save(any(Curso.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Curso creado = service.crearCurso("1º DAW", "2026/2027");

        assertNotNull(creado);
        assertEquals("1º DAW", creado.getNombre());
        assertEquals("2026/2027", creado.getPeriodoAcademico());
        verify(cursoRepository).save(any(Curso.class));
    }

    @Test
    void crearCurso_conFormatoInvalido_lanzaFormatoPeriodoInvalidoException() {
        assertThrows(FormatoPeriodoInvalidoException.class, () -> service.crearCurso("1º DAW", "2026-2027"));
        assertThrows(FormatoPeriodoInvalidoException.class, () -> service.crearCurso("1º DAW", "26/27"));
        assertThrows(FormatoPeriodoInvalidoException.class, () -> service.crearCurso("1º DAW", null));
    }

    @Test
    void crearCurso_conMismoNombreYPeriodo_lanzaRecursoDuplicadoException() {
        when(cursoRepository.existsByNombreAndPeriodoAcademico("1º DAW", "2026/2027")).thenReturn(true);

        assertThrows(RecursoDuplicadoException.class, () -> service.crearCurso("1º DAW", "2026/2027"));
    }

    @Test
    void editarCurso_conDatosValidos_actualizaCorrectamente() {
        Curso curso = new Curso(1, "1º DAW", "2025/2026", true);
        when(cursoRepository.findById(1)).thenReturn(Optional.of(curso));
        when(cursoRepository.existsByNombreAndPeriodoAcademicoAndIdNot("1º DAW", "2026/2027", 1)).thenReturn(false);
        when(cursoRepository.save(any(Curso.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Curso editado = service.editarCurso(1, "1º DAW", "2026/2027", false);

        assertNotNull(editado);
        assertEquals("2026/2027", editado.getPeriodoAcademico());
        assertFalse(editado.isActivo());
        verify(cursoRepository).save(curso);
    }

    @Test
    void cambiarEstadoCurso_invierteEstado() {
        Curso curso = new Curso(1, "1º DAW", "2026/2027", true);
        when(cursoRepository.findById(1)).thenReturn(Optional.of(curso));
        when(cursoRepository.save(any(Curso.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.cambiarEstadoCurso(1);

        assertFalse(curso.isActivo());
        verify(cursoRepository).save(curso);
    }

    @Test
    void eliminarUsuario_conIdExistente_eliminaUsuario() {
        Usuario usuario = new Usuario();
        usuario.setId(1);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

        service.eliminarUsuario(1);

        verify(usuarioRepository).delete(usuario);
    }

    @Test
    void eliminarUsuario_conIdInexistente_lanzaRecursoNoEncontradoException() {
        when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.eliminarUsuario(99));
    }

    @Test
    void listarTodosLosCursos_devuelveCursosOrdenadosPorPeriodoDesc() {
        Curso curso1 = new Curso(1, "1º DAW", "2027/2028", true);
        Curso curso2 = new Curso(2, "1º DAW", "2026/2027", true);
        when(cursoRepository.findAllByOrderByPeriodoAcademicoDescNombreAsc()).thenReturn(List.of(curso1, curso2));

        List<Curso> resultado = service.listarTodosLosCursos();

        assertEquals(2, resultado.size());
        assertEquals("2027/2028", resultado.get(0).getPeriodoAcademico());
        assertEquals("2026/2027", resultado.get(1).getPeriodoAcademico());
        verify(cursoRepository).findAllByOrderByPeriodoAcademicoDescNombreAsc();
    }
}
