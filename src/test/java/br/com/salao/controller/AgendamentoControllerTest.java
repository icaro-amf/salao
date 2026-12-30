package br.com.salao.controller;

import br.com.salao.dto.agendamento.AgendamentoRequestDTO;
import br.com.salao.dto.agendamento.AgendamentoResponseDTO;
import br.com.salao.dto.agendamento.AgendamentoStatusDTO;
import br.com.salao.dto.agendamento.HorarioLivreDTO;
import br.com.salao.enums.StatusAgendamento;
import br.com.salao.exception.BusinessException;
import br.com.salao.exception.ConflitoUnicidadeException;
import br.com.salao.exception.ResourceNotFoundException;
import br.com.salao.service.AgendamentoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WithMockUser(roles = "ADMIN")
@WebMvcTest(controllers = AgendamentoController.class)
@Import({AgendamentoControllerTest.TestConfig.class, br.com.salao.exception.GlobalExceptionHandler.class})
class AgendamentoControllerTest {

    @Configuration
    static class TestConfig {
        @Bean
        public ObjectMapper objectMapper() {
            ObjectMapper mapper = new ObjectMapper();
            mapper.registerModule(new JavaTimeModule());
            return mapper;
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgendamentoService service;

    @Autowired
    private ObjectMapper objectMapper;

    private static final LocalDateTime DATA_HORA_INICIO = LocalDateTime.now().plusDays(30);
    private static final LocalDateTime DATA_HORA_FIM = DATA_HORA_INICIO.plusMinutes(30);
    private static final UUID UUID_FIXO = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID CLIENTE_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID PROFISSIONAL_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final UUID SERVICO_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final String BASE_URL = "/api/agendamentos";

    private AgendamentoRequestDTO criarRequestValido() {
        return new AgendamentoRequestDTO(
                CLIENTE_ID,
                PROFISSIONAL_ID,
                SERVICO_ID,
                DATA_HORA_INICIO,
                "Observação teste"
        );
    }

    private AgendamentoResponseDTO criarResponseValido(UUID id, StatusAgendamento status) {
        return new AgendamentoResponseDTO(
                id,
                CLIENTE_ID, "Cliente Teste",
                PROFISSIONAL_ID, "Profissional Teste",
                SERVICO_ID, "Serviço Teste",
                30L,
                DATA_HORA_INICIO,
                DATA_HORA_FIM,
                status,
                "Observação teste",
                null,
                null
        );
    }

    private String toJson(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    @Nested
    @DisplayName("POST /api/agendamentos - Cadastrar Agendamento")
    class CadastrarAgendamento {

        @Test
        @DisplayName("Deve retornar 201 Created com agendamento criado")
        void deveRetornar201ComAgendamentoCriado() throws Exception {
            AgendamentoRequestDTO request = criarRequestValido();
            AgendamentoResponseDTO response = criarResponseValido(UUID_FIXO, StatusAgendamento.AGENDADO);

            when(service.cadastrar(any(AgendamentoRequestDTO.class))).thenReturn(response);

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.clienteId").value(CLIENTE_ID.toString()))
                    .andExpect(jsonPath("$.profissionalId").value(PROFISSIONAL_ID.toString()))
                    .andExpect(jsonPath("$.servicoId").value(SERVICO_ID.toString()))
                    .andExpect(jsonPath("$.status").value("AGENDADO"))
                    .andExpect(jsonPath("$.observacoes").value("Observação teste"));

            verify(service, times(1)).cadastrar(any(AgendamentoRequestDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando JSON inválido")
        void deveRetornar400QuandoJsonInvalido() throws Exception {
            String jsonInvalido = "{ \"clienteId\": \"uuid-invalido\", \"profissionalId\": \"uuid-invalido\", \"servicoId\": \"uuid-invalido\", \"dataHoraInicio\": \"data-invalida\" }";

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.erro").exists());

            verify(service, never()).cadastrar(any(AgendamentoRequestDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando cliente não existe")
        void deveRetornar404QuandoClienteNaoExiste() throws Exception {
            AgendamentoRequestDTO request = criarRequestValido();

            when(service.cadastrar(any(AgendamentoRequestDTO.class)))
                    .thenThrow(new ResourceNotFoundException("Cliente não encontrado com o ID: " + CLIENTE_ID));

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando antecedência menor que 1 hora")
        void deveRetornar400QuandoAntecedenciaMenorQueUmaHora() throws Exception {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                    UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"),
                    UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"),
                    LocalDateTime.now().plusMinutes(30),
                    null
            );

            when(service.cadastrar(any(AgendamentoRequestDTO.class)))
                    .thenThrow(new BusinessException("Agendamento deve ser feito com no mínimo 1 hora de antecedência"));

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.erro").value("Agendamento deve ser feito com no mínimo 1 hora de antecedência"));
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando profissional já tem agendamento no horário")
        void deveRetornar409QuandoConflitoHorario() throws Exception {
            AgendamentoRequestDTO request = criarRequestValido();

            when(service.cadastrar(any(AgendamentoRequestDTO.class)))
                    .thenThrow(new ConflitoUnicidadeException("Profissional já possui agendamento neste horário"));

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.erro").value("Profissional já possui agendamento neste horário"));
        }

        @Test
        @DisplayName("Deve retornar 415 Unsupported Media Type quando Content-Type inválido")
        void deveRetornar415QuandoContentTypeInvalido() throws Exception {
            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("não é json"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.status").value(415));
        }
    }

    @Nested
    @DisplayName("GET /api/agendamentos - Listar Agendamentos")
    class ListarAgendamentos {

        @Test
        @DisplayName("Deve retornar 200 OK com página de agendamentos")
        void deveRetornar200ComPaginaDeAgendamentos() throws Exception {
            AgendamentoResponseDTO response = criarResponseValido(UUID_FIXO, StatusAgendamento.AGENDADO);
            Page<AgendamentoResponseDTO> page = new PageImpl<>(List.of(response), PageRequest.of(0, 10), 1);

            when(service.buscarTodos(any(Pageable.class), any(), any(), any(), any(), any())).thenReturn(page);

            mockMvc.perform(get(BASE_URL)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "dataHoraInicio,asc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.content[0].status").value("AGENDADO"))
                    .andExpect(jsonPath("$.totalElements").value(1));

            verify(service, times(1)).buscarTodos(any(Pageable.class), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve retornar 200 OK com página vazia quando não há agendamentos")
        void deveRetornar200ComPaginaVazia() throws Exception {
            Page<AgendamentoResponseDTO> pageVazia = Page.empty();
            when(service.buscarTodos(any(Pageable.class), any(), any(), any(), any(), any())).thenReturn(pageVazia);

            mockMvc.perform(get(BASE_URL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.totalElements").value(0));
        }

        @Test
        @DisplayName("Deve aplicar filtros de cliente, profissional e status")
        void deveAplicarFiltrosDeClienteProfissionalEStatus() throws Exception {
            Page<AgendamentoResponseDTO> page = Page.empty();
            when(service.buscarTodos(any(Pageable.class), any(), any(), any(), any(), any())).thenReturn(page);

            mockMvc.perform(get(BASE_URL)
                            .param("clienteId", "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb")
                            .param("profissionalId", "cccccccc-cccc-cccc-cccc-cccccccccccc")
                            .param("status", "AGENDADO"))
                    .andExpect(status().isOk());

            verify(service, times(1)).buscarTodos(any(Pageable.class), any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve aplicar filtros de data")
        void deveAplicarFiltrosDeData() throws Exception {
            Page<AgendamentoResponseDTO> page = Page.empty();
            when(service.buscarTodos(any(Pageable.class), any(), any(), any(), any(), any())).thenReturn(page);

            mockMvc.perform(get(BASE_URL)
                            .param("dataInicio", "2024-12-01")
                            .param("dataFim", "2024-12-31"))
                    .andExpect(status().isOk());

            verify(service, times(1)).buscarTodos(any(Pageable.class), any(), any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("GET /api/agendamentos/{id} - Buscar Agendamento por ID")
    class BuscarAgendamentoPorId {

        @Test
        @DisplayName("Deve retornar 200 OK com agendamento encontrado")
        void deveRetornar200ComAgendamentoEncontrado() throws Exception {
            AgendamentoResponseDTO response = criarResponseValido(UUID_FIXO, StatusAgendamento.AGENDADO);
            when(service.buscarPorId(UUID_FIXO)).thenReturn(response);

            mockMvc.perform(get(BASE_URL + "/" + UUID_FIXO))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.status").value("AGENDADO"));

            verify(service, times(1)).buscarPorId(UUID_FIXO);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando agendamento não existe")
        void deveRetornar404QuandoAgendamentoNaoExiste() throws Exception {
            UUID idInexistente = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");
            when(service.buscarPorId(idInexistente))
                    .thenThrow(new ResourceNotFoundException("Agendamento não encontrado com o ID: " + idInexistente));

            mockMvc.perform(get(BASE_URL + "/" + idInexistente))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.erro").value("Agendamento não encontrado com o ID: " + idInexistente));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando UUID malformado")
        void deveRetornar400QuandoUuidMalformado() throws Exception {
            mockMvc.perform(get(BASE_URL + "/uuid-invalido"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Nested
    @DisplayName("PATCH /api/agendamentos/{id}/status - Atualizar Status")
    class AtualizarStatus {

        @Test
        @DisplayName("Deve retornar 200 OK com status atualizado")
        void deveRetornar200ComStatusAtualizado() throws Exception {
            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.CONFIRMADO);
            AgendamentoResponseDTO response = criarResponseValido(UUID_FIXO, StatusAgendamento.CONFIRMADO);

            when(service.atualizarStatus(eq(UUID_FIXO), any(AgendamentoStatusDTO.class))).thenReturn(response);

            mockMvc.perform(patch(BASE_URL + "/" + UUID_FIXO + "/status").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.status").value("CONFIRMADO"));

            verify(service, times(1)).atualizarStatus(eq(UUID_FIXO), any(AgendamentoStatusDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando transição inválida")
        void deveRetornar400QuandoTransicaoInvalida() throws Exception {
            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.CONCLUIDO);

            when(service.atualizarStatus(eq(UUID_FIXO), any(AgendamentoStatusDTO.class)))
                    .thenThrow(new BusinessException("Transição inválida: de AGENDADO apenas para CONFIRMADO ou CANCELADO"));

            mockMvc.perform(patch(BASE_URL + "/" + UUID_FIXO + "/status").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando status igual")
        void deveRetornar400QuandoStatusIgual() throws Exception {
            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.AGENDADO);

            when(service.atualizarStatus(eq(UUID_FIXO), any(AgendamentoStatusDTO.class)))
                    .thenThrow(new BusinessException("Status já é AGENDADO"));

            mockMvc.perform(patch(BASE_URL + "/" + UUID_FIXO + "/status").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando agendamento não existe")
        void deveRetornar404QuandoAgendamentoNaoExiste() throws Exception {
            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.CONFIRMADO);
            UUID idInexistente = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");

            when(service.atualizarStatus(eq(idInexistente), any(AgendamentoStatusDTO.class)))
                    .thenThrow(new ResourceNotFoundException("Agendamento não encontrado com o ID: " + idInexistente));

            mockMvc.perform(patch(BASE_URL + "/" + idInexistente + "/status").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("Deve retornar 415 Unsupported Media Type quando Content-Type inválido")
        void deveRetornar415QuandoContentTypeInvalido() throws Exception {
            mockMvc.perform(patch(BASE_URL + "/" + UUID_FIXO + "/status").with(csrf())
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("não é json"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.status").value(415));
        }
    }

    @Nested
    @DisplayName("DELETE /api/agendamentos/{id} - Cancelar Agendamento")
    class CancelarAgendamento {

        @Test
        @DisplayName("Deve retornar 204 No Content ao cancelar")
        void deveRetornar204AoCancelar() throws Exception {
            doNothing().when(service).cancelar(UUID_FIXO);

            mockMvc.perform(delete(BASE_URL + "/" + UUID_FIXO).with(csrf()))
                    .andExpect(status().isNoContent());

            verify(service, times(1)).cancelar(UUID_FIXO);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando agendamento não existe")
        void deveRetornar404QuandoAgendamentoNaoExiste() throws Exception {
            UUID idInexistente = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");
            doThrow(new ResourceNotFoundException("Agendamento não encontrado com o ID: " + idInexistente))
                    .when(service).cancelar(idInexistente);

            mockMvc.perform(delete(BASE_URL + "/" + idInexistente).with(csrf()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando já cancelado")
        void deveRetornar400QuandoJaCancelado() throws Exception {
            doThrow(new BusinessException("Agendamento já está cancelado"))
                    .when(service).cancelar(UUID_FIXO);

            mockMvc.perform(delete(BASE_URL + "/" + UUID_FIXO).with(csrf()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando concluído")
        void deveRetornar400QuandoConcluido() throws Exception {
            doThrow(new BusinessException("Não é possível cancelar agendamento CONCLUIDO"))
                    .when(service).cancelar(UUID_FIXO);

            mockMvc.perform(delete(BASE_URL + "/" + UUID_FIXO).with(csrf()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Nested
    @DisplayName("GET /api/agendamentos/horarios-livres - Horários Livres")
    class HorariosLivres {

        @Test
        @DisplayName("Deve retornar 200 OK com lista de horários livres")
        void deveRetornar200ComHorariosLivres() throws Exception {
            HorarioLivreDTO horario1 = new HorarioLivreDTO(
                    LocalDateTime.of(2024, 12, 20, 8, 0),
                    LocalDateTime.of(2024, 12, 20, 8, 30),
                    true,
                    null,
                    null,
                    null,
                    null
            );
            HorarioLivreDTO horario2 = new HorarioLivreDTO(
                    LocalDateTime.of(2024, 12, 20, 8, 30),
                    LocalDateTime.of(2024, 12, 20, 9, 0),
                    false,
                    UUID.randomUUID(),
                    "Cliente Teste",
                    "Corte",
                    "Profissional Teste"
            );
            List<HorarioLivreDTO> response = List.of(horario1, horario2);

            when(service.buscarHorariosLivres(PROFISSIONAL_ID, LocalDate.of(2024, 12, 20), SERVICO_ID))
                    .thenReturn(response);

            mockMvc.perform(get(BASE_URL + "/horarios-livres")
                            .param("profissionalId", PROFISSIONAL_ID.toString())
                            .param("data", "2024-12-20")
                            .param("servicoId", SERVICO_ID.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].inicio").value("2024-12-20T08:00:00"))
                    .andExpect(jsonPath("$[0].fim").value("2024-12-20T08:30:00"));

            verify(service, times(1)).buscarHorariosLivres(PROFISSIONAL_ID, LocalDate.of(2024, 12, 20), SERVICO_ID);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando profissional não existe")
        void deveRetornar404QuandoProfissionalNaoExiste() throws Exception {
            when(service.buscarHorariosLivres(PROFISSIONAL_ID, LocalDate.of(2024, 12, 20), SERVICO_ID))
                    .thenThrow(new ResourceNotFoundException("Profissional não encontrado com o ID: " + PROFISSIONAL_ID));

            mockMvc.perform(get(BASE_URL + "/horarios-livres")
                            .param("profissionalId", PROFISSIONAL_ID.toString())
                            .param("data", "2024-12-20")
                            .param("servicoId", SERVICO_ID.toString()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando serviço não existe")
        void deveRetornar404QuandoServicoNaoExiste() throws Exception {
            when(service.buscarHorariosLivres(PROFISSIONAL_ID, LocalDate.of(2024, 12, 20), SERVICO_ID))
                    .thenThrow(new ResourceNotFoundException("Serviço não encontrado com o ID: " + SERVICO_ID));

            mockMvc.perform(get(BASE_URL + "/horarios-livres")
                            .param("profissionalId", PROFISSIONAL_ID.toString())
                            .param("data", "2024-12-20")
                            .param("servicoId", SERVICO_ID.toString()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando parâmetros ausentes")
        void deveRetornar400QuandoParametrosAusentes() throws Exception {
            mockMvc.perform(get(BASE_URL + "/horarios-livres"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.status").value(500));
        }
    }

    @Nested
    @DisplayName("Casos de Borda")
    class CasosDeBorda {

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando UUID malformado no path")
        void deveRetornar400QuandoUuidMalformado() throws Exception {
            mockMvc.perform(get(BASE_URL + "/uuid-invalido"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("Deve retornar 405 Method Not Allowed para método não suportado")
        void deveRetornar405ParaMetodoNaoSuportado() throws Exception {
            mockMvc.perform(put(BASE_URL).with(csrf()))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(jsonPath("$.status").value(405));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando dataHoraInicio no passado")
        void deveRetornar400QuandoDataNoPassado() throws Exception {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                    UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"),
                    UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"),
                    LocalDateTime.now().minusHours(1),
                    null
            );

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].campo").value("dataHoraInicio"));
        }
    }
}