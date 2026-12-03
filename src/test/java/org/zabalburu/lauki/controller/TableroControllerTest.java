package org.zabalburu.lauki.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.zabalburu.lauki.config.SecurityConfig;
import org.zabalburu.lauki.domain.Grupo;
import org.zabalburu.lauki.domain.MiembroGrupo;
import org.zabalburu.lauki.domain.Tarea;
import org.zabalburu.lauki.domain.enums.EstadoTarea;
import org.zabalburu.lauki.domain.enums.TipoEventoLog;
import org.zabalburu.lauki.dto.request.ComentarioRequest;
import org.zabalburu.lauki.dto.request.CrearTareaRequest;
import org.zabalburu.lauki.dto.response.LogTareaResponse;
import org.zabalburu.lauki.dto.response.TareaResponse;
import org.zabalburu.lauki.exception.RecursoNoEncontradoException;
import org.zabalburu.lauki.exception.UsuarioNoPerteneceAlGrupoException;
import org.zabalburu.lauki.mapper.FaseMapper.FaseDTO;
import org.zabalburu.lauki.service.EquipoFaseService;
import org.zabalburu.lauki.service.KanbanTareaService;

@WebMvcTest({TableroController.class, TareaApiController.class})
@Import(SecurityConfig.class)
@WithMockUser(username = TableroControllerTest.ALUMNO, roles = "ESTUDIANTE")
class TableroControllerTest {

    static final String ALUMNO = "alumno@lauki.test";
    private static final String TABLERO = "/estudiante/tablero";
    private static final String CREAR = "/estudiante/tareas/crear";
    private static final String COMENTAR = "/estudiante/tareas/31/comentar";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Autowired MockMvc mvc;
    @MockBean EquipoFaseService equipo;
    @MockBean KanbanTareaService kanban;

    @BeforeEach
    void prepararGrupoActivo() {
        Grupo grupo = new Grupo();
        grupo.setId(5);
        MiembroGrupo miembro = new MiembroGrupo();
        miembro.setGrupo(grupo);
        when(equipo.obtenerGrupoActivo(ALUMNO)).thenReturn(miembro);
        when(equipo.listarFases(ALUMNO)).thenReturn(List.of(
                new FaseDTO(17, 5, "Análisis", 1), new FaseDTO(24, 5, "Diseño", 2)));
    }

    @Test
    void crearEnOtraFaseConservaElFiltro() throws Exception {
        mvc.perform(post(CREAR).with(csrf())
                        .param("titulo", "Preparar informe").param("faseId", "24").param("faseFiltroId", "17"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(TABLERO + "?faseId=17"))
                .andExpect(flash().attributeExists("toastExito"));
        verify(kanban).crearTarea(eq(ALUMNO), argThat(
                solicitud -> Integer.valueOf(24).equals(solicitud.faseId())));
    }

    @Test
    void crearConTodasLasFasesVuelveAlTableroSinFiltro() throws Exception {
        mvc.perform(post(CREAR).with(csrf())
                        .param("titulo", "Preparar informe").param("faseId", "24").param("faseFiltroId", ""))
                .andExpect(redirectedUrl(TABLERO));
    }

    @Test
    void conservaElFiltroEnErroresDeValidacionYDeNegocio() throws Exception {
        mvc.perform(post(CREAR).with(csrf())
                        .param("titulo", "").param("faseId", "24").param("faseFiltroId", "17"))
                .andExpect(redirectedUrl(TABLERO + "?faseId=17"))
                .andExpect(flash().attributeExists("toastError"));
        verifyNoInteractions(kanban);

        when(kanban.crearTarea(eq(ALUMNO), any(CrearTareaRequest.class)))
                .thenThrow(new UsuarioNoPerteneceAlGrupoException(9, 8));
        mvc.perform(post(CREAR).with(csrf())
                        .param("titulo", "Preparar informe").param("faseId", "91").param("faseFiltroId", "17"))
                .andExpect(redirectedUrl(TABLERO + "?faseId=17"))
                .andExpect(flash().attributeExists("toastError"));
    }

    @Test
    void tableroSeleccionaUnaFaseDisponibleYRenderizaLosEventosOrdenados() throws Exception {
        when(kanban.listarTareas(ALUMNO, 5)).thenReturn(List.of(respuestaTarea()));
        mvc.perform(get(TABLERO).param("faseId", "17"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("faseFiltroId", 17))
                .andExpect(content().string(containsString("data-student-selects")))
                .andExpect(content().string(containsString("data-open-task-logs")))
                .andExpect(content().string(containsString("data-task-logs")))
                .andExpect(content().string(containsString("tabindex=\"0\"")))
                .andExpect(content().string(containsString("aria-label=\"Eventos de la tarea\"")))
                .andExpect(content().string(containsString("Bloqueo · bloqueada")))
                .andExpect(content().string(containsString("Esperando material")))
                .andExpect(content().string(containsString("Marta Ruiz")))
                .andExpect(content().string(containsString("&lt;b&gt;Revisado&lt;/b&gt;")))
                .andExpect(content().string(not(containsString("<b>Revisado</b>"))))
                .andExpect(result -> {
                    var tareas = (List<?>) result.getModelAndView().getModel().get("tareasBloqueadas");
                    var task = (TableroController.TareaVista) tareas.getFirst();
                    assertThat(task.logs()).extracting(LogTareaResponse::tipoEvento)
                            .containsExactly(TipoEventoLog.COMENTARIO, TipoEventoLog.BLOQUEO);
                });
    }

    @ParameterizedTest
    @EnumSource(EstadoTarea.class)
    void tableroRenderizaLaTarjetaCompletaSinResponsableNiComentarios(EstadoTarea estado) throws Exception {
        var creacion = new LogTareaResponse(1, TipoEventoLog.CREACION, EstadoTarea.PENDIENTE,
                null, FECHA, 9, "Marta Ruiz");
        var tarea = new TareaResponse(31, "Preparar informe", null, estado, 17, "Análisis", 1,
                null, null, FECHA, null, null, null, null, 0, List.of(creacion));
        when(kanban.listarTareas(ALUMNO, 5)).thenReturn(List.of(tarea));

        mvc.perform(get(TABLERO).param("faseId", "17"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("faseFiltroId", 17))
                .andExpect(result -> {
                    var html = result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
                    assertThat(html).doesNotContain("Preparar boceto").contains("data-task-id=\"31\"");
                    int tarjeta = html.indexOf("data-task-id=\"31\"");
                    assertThat(html.substring(tarjeta, html.indexOf("</section>", tarjeta)))
                            .contains("data-task-fase-id=\"17\"", "data-task-status=\"" + estado.name() + "\"",
                                    "data-has-responsable=\"false\"", "data-open-edit-task", "Preparar informe",
                                    "FASE 1 · ANÁLISIS", "2026-12-01", "data-open-desc-task", "data-open-comments-task",
                                    "<span data-task-comment-count>0</span>", "data-open-task-logs",
                                    "data-task-comments", "data-task-logs", "Creacion · pendiente", "Marta Ruiz",
                                    "task-card__avatar--unassigned", "bi-exclamation-triangle")
                            .doesNotContain("is-filled");
                });
    }

    @Test
    void tableroIgnoraUnIdDeFaseQueNoPerteneceAlGrupo() throws Exception {
        mvc.perform(get(TABLERO).param("faseId", "91"))
                .andExpect(status().isOk())
                .andExpect(model().attributeDoesNotExist("faseFiltroId"));
    }

    @Test
    void comentarioRestDevuelveElComentarioPersistidoYElHistorial() throws Exception {
        when(kanban.comentar(ALUMNO, 31, new ComentarioRequest("<b>Revisado</b>"))).thenReturn(respuestaTarea());
        mvc.perform(post(COMENTAR).with(csrf()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("comentario", "<b>Revisado</b>"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(31))
                .andExpect(jsonPath("$.totalComentarios").value(1))
                .andExpect(jsonPath("$.logs[1].comentario").value("<b>Revisado</b>"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "2147483648", "0", "-1"})
    void comentarioRestRechazaIdInvalidoConErrorJson(String id) throws Exception {
        mvc.perform(post("/estudiante/tareas/{id}/comentar", id).with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED).param("comentario", "Texto"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.codigo").value(400))
                .andExpect(jsonPath("$.mensaje").value("El ID de la tarea debe ser un entero positivo"));
        verifyNoInteractions(kanban);
    }

    @Test
    void comentarioRestMantieneElNoEncontradoParaUnIdValido() throws Exception {
        when(kanban.comentar(ALUMNO, 31, new ComentarioRequest("Texto")))
                .thenThrow(new RecursoNoEncontradoException(Tarea.class, 31));
        mvc.perform(post(COMENTAR).with(csrf()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("comentario", "Texto"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value(404));
    }

    @Test
    void formularioMvcDeComentariosSigueAceptandoContenidoYConservaElFiltro() throws Exception {
        mvc.perform(post("/estudiante/tareas/comentar").with(csrf())
                        .param("tareaId", "31").param("contenido", "Texto").param("faseFiltroId", "17"))
                .andExpect(redirectedUrl(TABLERO + "?faseId=17"))
                .andExpect(flash().attributeExists("toastExito"));
        verify(kanban).comentar(ALUMNO, 31, new ComentarioRequest("Texto"));
    }

    @Test
    void comentarioRestRequiereCsrfYRechazaTextoEnBlanco() throws Exception {
        mvc.perform(post(COMENTAR).contentType(MediaType.APPLICATION_FORM_URLENCODED).param("comentario", "Texto"))
                .andExpect(status().isForbidden());
        mvc.perform(post(COMENTAR).with(csrf()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("comentario", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje", containsString("El comentario no puede estar vacío")));
        verifyNoInteractions(kanban);
    }

    @Test
    void comentarioRestConservaElErrorDeAutorizacionDelServicio() throws Exception {
        when(kanban.comentar(ALUMNO, 31, new ComentarioRequest("Texto")))
                .thenThrow(new UsuarioNoPerteneceAlGrupoException(9, 8));
        mvc.perform(post(COMENTAR).with(csrf()).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("comentario", "Texto"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("El usuario 9 no pertenece al grupo 8"));
    }

    @Test
    void editarTareaEnviaColaboradoresYConservaElFiltro() throws Exception {
        mvc.perform(post("/estudiante/tareas/editar").with(csrf())
                        .param("id", "31")
                        .param("titulo", "Informe final")
                        .param("faseId", "17")
                        .param("responsableId", "9")
                        .param("colaboradorIds", "10", "11")
                        .param("faseFiltroId", "17"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(TABLERO + "?faseId=17"))
                .andExpect(flash().attributeExists("toastExito"));
        verify(kanban).editarTarea(ALUMNO, 31, "Informe final", 17, 9, List.of(10, 11));
    }

    @Test
    void bloquearReconstruyeElTableroConElFiltro() throws Exception {
        mvc.perform(post("/estudiante/tareas/bloquear").with(csrf())
                        .param("id", "31").param("motivoBloqueo", "Esperando material").param("faseFiltroId", "17"))
                .andExpect(redirectedUrl(TABLERO + "?faseId=17"))
                .andExpect(flash().attributeExists("toastExito"));
        verify(kanban).bloquear(eq(ALUMNO), argThat(solicitud -> "Esperando material".equals(solicitud.motivoBloqueo())));
    }

    private static TareaResponse respuestaTarea() {
        var bloqueo = new LogTareaResponse(1, TipoEventoLog.BLOQUEO, EstadoTarea.BLOQUEADA,
                "Esperando material", FECHA, 9, "Marta Ruiz");
        var comentario = new LogTareaResponse(2, TipoEventoLog.COMENTARIO, null,
                "<b>Revisado</b>", FECHA.plusMinutes(5), 9, "Marta Ruiz");
        return new TareaResponse(31, "Preparar informe", null, EstadoTarea.BLOQUEADA,
                17, "Análisis", 1, 9, "MR", FECHA, null, null, null, "Esperando material",
                1, List.of(bloqueo, comentario));
    }
}
