package org.zabalburu.lauki.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.zabalburu.lauki.config.SecurityConfig;
import org.zabalburu.lauki.domain.Fase;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Reto;
import org.zabalburu.lauki.domain.Tarea;
import org.zabalburu.lauki.domain.Usuario;
import org.zabalburu.lauki.domain.enums.EstadoReto;
import org.zabalburu.lauki.domain.enums.EstadoTarea;
import org.zabalburu.lauki.domain.enums.RolSistema;
import org.zabalburu.lauki.mapper.FaseMapper;
import org.zabalburu.lauki.repository.FaseRepository;
import org.zabalburu.lauki.repository.MiembroGrupoRepository;
import org.zabalburu.lauki.repository.TareaRepository;
import org.zabalburu.lauki.repository.UsuarioRepository;
import org.zabalburu.lauki.service.EquipoFaseService;

@WebMvcTest(GrupoFaseController.class)
@Import({SecurityConfig.class, EquipoFaseService.class, FaseMapper.class})
@WithMockUser(username = "alumna@example.test", roles = "ESTUDIANTE")
class GrupoFaseControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private UsuarioRepository usuarios;
    @MockBean private MiembroGrupoRepository miembros;
    @MockBean private FaseRepository fases;
    @MockBean private TareaRepository tareas;

    private final Usuario alumna = new Usuario(4, null, "Ane Alumna", "alumna@example.test",
            "", RolSistema.ESTUDIANTE, true);

    @BeforeEach
    void identificarAlumna() {
        when(usuarios.findByCorreoIgnoreCase(alumna.getCorreo())).thenReturn(Optional.of(alumna));
    }

    @Test
    void elDetalleHistoricoRenderizaCuatroColumnasConNavegacionYDatosDelGrupo() throws Exception {
        MiembroGrupo miembro = miembro(21, EstadoReto.FINALIZADO);
        when(miembros.findByUsuario_IdAndGrupo_Id(4, 21)).thenReturn(Optional.of(miembro));
        Tarea tarea = new Tarea();
        tarea.setTitulo("Revisión terminada");
        tarea.setEstadoTarea(EstadoTarea.EN_SUPERVISION);
        when(tareas.findAllByFase_Grupo_Id(21)).thenReturn(List.of(tarea));

        mvc.perform(get("/estudiante/historial/21"))
                .andExpect(status().isOk())
                .andExpect(view().name("estudiante/historial-detalle"))
                .andExpect(model().attribute("soloLectura", true))
                .andExpect(content().string(containsString("Reto 07 - Aplicación del equipo")))
                .andExpect(content().string(containsString("readonly-banner")))
                .andExpect(content().string(containsString("readonly-task-card--progreso")))
                .andExpect(content().string(containsString("Revisión terminada")))
                .andExpect(content().string(containsString("Sin asignar")))
                .andExpect(content().string(containsString("href=\"/estudiante/inicio\"")))
                .andExpect(content().string(containsString("href=\"/estudiante/historial\"")))
                .andExpect(content().string(not(containsString("CIERRE ·"))))
                .andExpect(content().string(not(containsString("draggable="))))
                .andExpect(result -> assertThat(Pattern.compile("class=\"readonly-kanban__column\"")
                        .matcher(result.getResponse().getContentAsString()).results().count()).isEqualTo(4))
                .andExpect(model().attribute("seccionActiva", "historial"));
    }

    @Test
    void elListadoEnlazaAlIdDelGrupoFinalizadoYOmiteLaFechaDeCreacion() throws Exception {
        when(miembros.findAllByUsuario_Id(4))
                .thenReturn(List.of(miembro(21, EstadoReto.FINALIZADO), miembro(22, EstadoReto.ACTIVO)));

        mvc.perform(get("/estudiante/historial"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/estudiante/historial/21\"")))
                .andExpect(content().string(not(containsString("href=\"/estudiante/historial/22\""))))
                .andExpect(content().string(not(containsString("2024-06-14"))))
                .andExpect(model().attribute("seccionActiva", "historial"));
    }

    @Test
    void bloqueaElDetalleDeUnGrupoAjenoODeUnRetoActivo() throws Exception {
        when(miembros.findByUsuario_IdAndGrupo_Id(4, 22)).thenReturn(Optional.of(miembro(22, EstadoReto.ACTIVO)));

        for (int idGrupo : List.of(20, 22)) {
            mvc.perform(get("/estudiante/historial/{idGrupo}", idGrupo))
                    .andExpect(redirectedUrl("/grupo/historial"))
                    .andExpect(flash().attributeExists("error"));
        }
        verifyNoInteractions(tareas);
    }

    @Test
    void unaFaseConOrdenOcupadoRedirigeYElErrorSeRenderiza() throws Exception {
        prepararFaseExistente();

        var resultado = mvc.perform(post("/estudiante/fases/crear").with(csrf())
                        .param("nombre", "Desarrollo").param("numeroOrden", "1"))
                .andExpect(redirectedUrl("/grupo/fases"))
                .andExpect(flash().attribute("toastError", "Ya existe una fase con ese número de orden en el grupo."))
                .andReturn();

        mvc.perform(get("/grupo/fases").flashAttrs(resultado.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ya existe una fase con ese número de orden en el grupo.")));
    }

    @Test
    void unOrdenDecimalDevuelveUnAvisoDeValidacion() throws Exception {
        mvc.perform(post("/estudiante/fases/crear").with(csrf())
                        .param("nombre", "Desarrollo").param("numeroOrden", "1.5"))
                .andExpect(redirectedUrl("/grupo/fases"))
                .andExpect(flash().attribute("toastError", "El orden de la fase debe ser un número entero positivo."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", ""})
    void elServicioRechazaOrdenesNoPositivosOFaltantes(String orden) throws Exception {
        mvc.perform(post("/estudiante/fases/crear").with(csrf())
                        .param("nombre", "Desarrollo").param("numeroOrden", orden))
                .andExpect(redirectedUrl("/grupo/fases"))
                .andExpect(flash().attribute("toastError", "El orden de la fase debe ser mayor o igual que 1"));
        verifyNoInteractions(fases);
    }

    @Test
    void creaConOrdenLibreEnSuGrupoAunqueExistaEnOtro() throws Exception {
        prepararFaseExistente();
        Grupo otroGrupo = miembro(23, EstadoReto.ACTIVO).getGrupo();
        when(fases.findAllByGrupo_IdOrderByOrdenAsc(23))
                .thenReturn(List.of(crearFase(9, "En otro grupo", 2, otroGrupo)));

        mvc.perform(post("/estudiante/fases/crear").with(csrf())
                        .param("nombre", "Desarrollo").param("numeroOrden", "2"))
                .andExpect(redirectedUrl("/grupo/fases"))
                .andExpect(flash().attribute("toastExito", "Fase creada correctamente"));

        verify(fases).save(argThat(fase -> fase.getOrden() == 2 && fase.getGrupo().getId() == 22));
        verify(fases, never()).findAllByGrupo_IdOrderByOrdenAsc(23);
    }

    @Test
    void alEditarSePuedeConservarElOrdenPropioPeroNoElDeOtraFase() throws Exception {
        Fase faseEditable = prepararFaseExistente();
        when(fases.findByIdAndGrupo_Id(8, 22)).thenReturn(Optional.of(faseEditable));
        Fase otraFase = crearFase(9, "Desarrollo", 2, faseEditable.getGrupo());
        when(fases.findAllByGrupo_IdOrderByOrdenAsc(22)).thenReturn(List.of(faseEditable, otraFase));

        mvc.perform(post("/estudiante/fases/editar").with(csrf())
                        .param("id", "8").param("nombre", "Nuevo nombre").param("orden", "2"))
                .andExpect(redirectedUrl("/grupo/fases"))
                .andExpect(flash().attribute("toastError", "Ya existe una fase con ese número de orden en el grupo."));
        verify(fases, never()).save(any(Fase.class));
        assertThat(faseEditable.getNombreFase()).isEqualTo("Análisis");
        assertThat(faseEditable.getOrden()).isEqualTo(1);

        mvc.perform(post("/estudiante/fases/editar").with(csrf())
                        .param("id", "8").param("nombre", "Nuevo nombre").param("orden", "1"))
                .andExpect(redirectedUrl("/grupo/fases"))
                .andExpect(flash().attribute("toastExito", "Fase actualizada correctamente"));
        verify(fases).save(faseEditable);
        assertThat(faseEditable.getNombreFase()).isEqualTo("Nuevo nombre");
        assertThat(faseEditable.getOrden()).isEqualTo(1);
    }

    private Fase prepararFaseExistente() {
        MiembroGrupo miembro = miembro(22, EstadoReto.ACTIVO);
        Fase fase = crearFase(8, "Análisis", 1, miembro.getGrupo());
        when(miembros.findFirstByUsuario_IdAndGrupo_Reto_EstadoReto(4, EstadoReto.ACTIVO))
                .thenReturn(Optional.of(miembro));
        when(miembros.existsByUsuario_IdAndGrupo_Id(4, 22)).thenReturn(true);
        when(fases.findAllByGrupo_IdOrderByOrdenAsc(22)).thenReturn(List.of(fase));
        return fase;
    }

    private Fase crearFase(int id, String nombre, int orden, Grupo grupo) {
        Fase fase = new Fase();
        fase.setId(id);
        fase.setNombreFase(nombre);
        fase.setOrden(orden);
        fase.setGrupo(grupo);
        return fase;
    }

    private MiembroGrupo miembro(int grupoId, EstadoReto estadoReto) {
        Reto reto = new Reto(7, null, "Aplicación del equipo", "", estadoReto);
        Grupo grupo = new Grupo(grupoId, reto, "Equipo", LocalDateTime.of(2024, 6, 14, 11, 0));
        return new MiembroGrupo(1, grupo, alumna, null);
    }
}
