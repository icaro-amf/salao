package br.com.salao.controller;

import br.com.salao.dto.profissional.ProfissionalRequestDTO;
import br.com.salao.dto.profissional.ProfissionalResponseDTO;
import br.com.salao.enums.Sexo;
import br.com.salao.enums.Status;
import br.com.salao.exception.ConflitoUnicidadeException;
import br.com.salao.exception.ResourceNotFoundException;
import br.com.salao.service.ProfissionalService;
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
@WebMvcTest(ProfissionalController.class)
@Import(ProfissionalControllerTest.TestConfig.class)
class ProfissionalControllerTest {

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
    private ProfissionalService service;

    @Autowired
    private ObjectMapper objectMapper;

    private static final LocalDate DATA_NASCIMENTO_FIXA = LocalDate.of(1990, 5, 10);
    private static final LocalDateTime DATA_CADASTRO_FIXA = LocalDateTime.of(2024, 1, 15, 10, 30);
    private static final LocalDateTime DATA_ATUALIZACAO_FIXA = LocalDateTime.of(2024, 1, 20, 14, 45);
    private static final UUID UUID_FIXO = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID SERVICO_ID_1 = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID SERVICO_ID_2 = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final String BASE_URL = "/api/profissionais";

    private ProfissionalRequestDTO criarRequestValido() {
        return new ProfissionalRequestDTO(
                "João Silva",
                "Cabeleireiro especialista",
                "joao@email.com",
                "11987654321",
                DATA_NASCIMENTO_FIXA,
                Sexo.MASCULINO,
                List.of()
        );
    }

    private ProfissionalResponseDTO criarResponseValido(UUID id, List<UUID> servicosIds) {
        return new ProfissionalResponseDTO(
                id,
                "João Silva",
                "Cabeleireiro especialista",
                "joao@email.com",
                "11987654321",
                DATA_NASCIMENTO_FIXA,
                Status.ATIVO,
                Sexo.MASCULINO,
                DATA_CADASTRO_FIXA,
                DATA_ATUALIZACAO_FIXA,
                servicosIds
        );
    }

    private String toJson(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    @Nested
    @DisplayName("POST /api/profissionais - Cadastrar Profissional")
    class CadastrarProfissional {

        @Test
        @DisplayName("Deve retornar 201 Created com profissional criado")
        void deveRetornar201ComProfissionalCriado() throws Exception {
            ProfissionalRequestDTO request = criarRequestValido();
            ProfissionalResponseDTO response = criarResponseValido(UUID_FIXO, List.of());

            when(service.cadastrar(any(ProfissionalRequestDTO.class))).thenReturn(response);

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.nome").value("João Silva"))
                    .andExpect(jsonPath("$.email").value("joao@email.com"))
                    .andExpect(jsonPath("$.telefone").value("11987654321"))
                    .andExpect(jsonPath("$.status").value("ATIVO"))
                    .andExpect(jsonPath("$.sexo").value("MASCULINO"))
                    .andExpect(jsonPath("$.servicosIds").isArray())
                    .andExpect(jsonPath("$.servicosIds").isEmpty());

            verify(service, times(1)).cadastrar(any(ProfissionalRequestDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 201 Created com profissional e serviços vinculados")
        void deveRetornar201ComProfissionalEServicosVinculados() throws Exception {
            ProfissionalRequestDTO request = new ProfissionalRequestDTO(
                    "João Silva",
                    "Cabeleireiro",
                    "joao@email.com",
                    "11987654321",
                    DATA_NASCIMENTO_FIXA,
                    Sexo.MASCULINO,
                    List.of(SERVICO_ID_1, SERVICO_ID_2)
            );
            ProfissionalResponseDTO response = criarResponseValido(UUID_FIXO, List.of(SERVICO_ID_1, SERVICO_ID_2));

            when(service.cadastrar(any(ProfissionalRequestDTO.class))).thenReturn(response);

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.servicosIds").isArray())
                    .andExpect(jsonPath("$.servicosIds", hasSize(2)));

            verify(service, times(1)).cadastrar(any(ProfissionalRequestDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando JSON inválido")
        void deveRetornar400QuandoJsonInvalido() throws Exception {
            String jsonInvalido = "{ \"nome\": \"João\", \"email\": \"invalido\", \"telefone\": \"123\", \"dataNascimento\": \"10/05/1990\", \"sexo\": \"MASCULINO\" }";

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$").isArray());

            verify(service, never()).cadastrar(any(ProfissionalRequestDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando email já existe")
        void deveRetornar409QuandoEmailJaExiste() throws Exception {
            ProfissionalRequestDTO request = criarRequestValido();

            when(service.cadastrar(any(ProfissionalRequestDTO.class)))
                    .thenThrow(new ConflitoUnicidadeException("E-mail indisponível para uso"));

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.erro").value("E-mail indisponível para uso"));
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando telefone já existe")
        void deveRetornar409QuandoTelefoneJaExiste() throws Exception {
            ProfissionalRequestDTO request = criarRequestValido();

            when(service.cadastrar(any(ProfissionalRequestDTO.class)))
                    .thenThrow(new ConflitoUnicidadeException("Telefone indisponível para uso"));

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.erro").value("Telefone indisponível para uso"));
        }
    }

    @Nested
    @DisplayName("GET /api/profissionais - Listar Profissionais")
    class ListarProfissionais {

        @Test
        @DisplayName("Deve retornar 200 OK com página de profissionais")
        void deveRetornar200ComPaginaDeProfissionais() throws Exception {
            ProfissionalResponseDTO response = criarResponseValido(UUID_FIXO, List.of());
            Page<ProfissionalResponseDTO> page = new PageImpl<>(List.of(response), PageRequest.of(0, 10), 1);

            when(service.buscarTodosProfissionais(any(Pageable.class))).thenReturn(page);

            mockMvc.perform(get(BASE_URL)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "nome,asc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.content[0].nome").value("João Silva"))
                    .andExpect(jsonPath("$.totalElements").value(1))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.number").value(0))
                    .andExpect(jsonPath("$.size").value(10));

            verify(service, times(1)).buscarTodosProfissionais(any(Pageable.class));
        }

        @Test
        @DisplayName("Deve retornar 200 OK com página vazia quando não há profissionais")
        void deveRetornar200ComPaginaVazia() throws Exception {
            Page<ProfissionalResponseDTO> pageVazia = Page.empty();
            when(service.buscarTodosProfissionais(any(Pageable.class))).thenReturn(pageVazia);

            mockMvc.perform(get(BASE_URL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.totalElements").value(0));
        }

        @Test
        @DisplayName("Deve aplicar paginação e ordenação personalizadas")
        void deveAplicarPaginacaoEOrdenacaoPersonalizadas() throws Exception {
            Page<ProfissionalResponseDTO> page = Page.empty();
            when(service.buscarTodosProfissionais(any(Pageable.class))).thenReturn(page);

            mockMvc.perform(get(BASE_URL)
                            .param("page", "1")
                            .param("size", "5")
                            .param("sort", "id,desc"))
                    .andExpect(status().isOk());

            verify(service, times(1)).buscarTodosProfissionais(argThat(p ->
                    p.getPageNumber() == 1 &&
                    p.getPageSize() == 5 &&
                    p.getSort().toString().contains("id: DESC")
            ));
        }
    }

    @Nested
    @DisplayName("GET /api/profissionais/{id} - Buscar Profissional por ID")
    class BuscarProfissionalPorId {

        @Test
        @DisplayName("Deve retornar 200 OK com profissional encontrado")
        void deveRetornar200ComProfissionalEncontrado() throws Exception {
            ProfissionalResponseDTO response = criarResponseValido(UUID_FIXO, List.of());
            when(service.buscarPorId(UUID_FIXO)).thenReturn(response);

            mockMvc.perform(get(BASE_URL + "/" + UUID_FIXO))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.nome").value("João Silva"))
                    .andExpect(jsonPath("$.status").value("ATIVO"));

            verify(service, times(1)).buscarPorId(UUID_FIXO);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando profissional não existe")
        void deveRetornar404QuandoProfissionalNaoExiste() throws Exception {
            UUID idInexistente = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
            when(service.buscarPorId(idInexistente))
                    .thenThrow(new ResourceNotFoundException("Profissional não encontrado com o ID: " + idInexistente));

            mockMvc.perform(get(BASE_URL + "/" + idInexistente))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.erro").value("Profissional não encontrado com o ID: " + idInexistente));
        }
    }

    @Nested
    @DisplayName("PUT /api/profissionais/{id} - Atualizar Profissional")
    class AtualizarProfissional {

        @Test
        @DisplayName("Deve retornar 200 OK com profissional atualizado")
        void deveRetornar200ComProfissionalAtualizado() throws Exception {
            ProfissionalRequestDTO request = new ProfissionalRequestDTO(
                    "João Santos",
                    "Barbeiro especialista",
                    "joao.novo@email.com",
                    "11999999999",
                    DATA_NASCIMENTO_FIXA,
                    Sexo.MASCULINO,
                    List.of()
            );
            ProfissionalResponseDTO response = new ProfissionalResponseDTO(
                    UUID_FIXO, "João Santos", "Barbeiro especialista", "joao.novo@email.com", "11999999999",
                    DATA_NASCIMENTO_FIXA, Status.ATIVO, Sexo.MASCULINO, DATA_CADASTRO_FIXA, DATA_ATUALIZACAO_FIXA, List.of()
            );

            when(service.atualizar(eq(UUID_FIXO), any(ProfissionalRequestDTO.class))).thenReturn(response);

            mockMvc.perform(put(BASE_URL + "/" + UUID_FIXO).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(UUID_FIXO.toString()))
                    .andExpect(jsonPath("$.nome").value("João Santos"))
                    .andExpect(jsonPath("$.telefone").value("11999999999"));

            verify(service, times(1)).atualizar(eq(UUID_FIXO), any(ProfissionalRequestDTO.class));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando ID não existe")
        void deveRetornar404QuandoIdNaoExisteAoAtualizar() throws Exception {
            ProfissionalRequestDTO request = criarRequestValido();
            UUID idInexistente = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");

            when(service.atualizar(eq(idInexistente), any(ProfissionalRequestDTO.class)))
                    .thenThrow(new ResourceNotFoundException("Profissional não encontrado com o ID: " + idInexistente));

            mockMvc.perform(put(BASE_URL + "/" + idInexistente).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando JSON inválido")
        void deveRetornar400QuandoJsonInvalidoAoAtualizar() throws Exception {
            String jsonInvalido = "{ \"nome\": \"\", \"email\": \"invalido\", \"telefone\": \"123\", \"dataNascimento\": \"10/05/1990\", \"sexo\": \"MASCULINO\" }";

            mockMvc.perform(put(BASE_URL + "/" + UUID_FIXO).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonInvalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$").isArray());
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando email de outro profissional")
        void deveRetornar409QuandoEmailDeOutroProfissional() throws Exception {
            ProfissionalRequestDTO request = criarRequestValido();

            when(service.atualizar(eq(UUID_FIXO), any(ProfissionalRequestDTO.class)))
                    .thenThrow(new ConflitoUnicidadeException("Este e-mail não está disponível."));

            mockMvc.perform(put(BASE_URL + "/" + UUID_FIXO).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409));
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando telefone de outro profissional")
        void deveRetornar409QuandoTelefoneDeOutroProfissional() throws Exception {
            ProfissionalRequestDTO request = criarRequestValido();

            when(service.atualizar(eq(UUID_FIXO), any(ProfissionalRequestDTO.class)))
                    .thenThrow(new ConflitoUnicidadeException("Este telefone não está disponível."));

            mockMvc.perform(put(BASE_URL + "/" + UUID_FIXO).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409));
        }
    }

    @Nested
    @DisplayName("PUT /api/profissionais/{id}/desativar - Desativar Profissional")
    class DesativarProfissional {

        @Test
        @DisplayName("Deve retornar 204 No Content ao desativar")
        void deveRetornar204AoDesativar() throws Exception {
            doNothing().when(service).desativar(UUID_FIXO);

            mockMvc.perform(put(BASE_URL + "/" + UUID_FIXO + "/desativar").with(csrf()))
                    .andExpect(status().isNoContent());

            verify(service, times(1)).desativar(UUID_FIXO);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando ID não existe")
        void deveRetornar404QuandoIdNaoExisteAoDesativar() throws Exception {
            UUID idInexistente = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
            doThrow(new ResourceNotFoundException("Profissional não encontrado com o ID: " + idInexistente))
                    .when(service).desativar(idInexistente);

            mockMvc.perform(put(BASE_URL + "/" + idInexistente + "/desativar").with(csrf()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("DELETE /api/profissionais/{id} - Excluir Profissional")
    class ExcluirProfissional {

        @Test
        @DisplayName("Deve retornar 204 No Content ao excluir")
        void deveRetornar204AoExcluir() throws Exception {
            doNothing().when(service).excluir(UUID_FIXO);

            mockMvc.perform(delete(BASE_URL + "/" + UUID_FIXO).with(csrf()))
                    .andExpect(status().isNoContent());

            verify(service, times(1)).excluir(UUID_FIXO);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando ID não existe")
        void deveRetornar404QuandoIdNaoExisteAoExcluir() throws Exception {
            UUID idInexistente = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
            doThrow(new ResourceNotFoundException("Profissional não encontrado para exclusão com o ID: " + idInexistente))
                    .when(service).excluir(idInexistente);

            mockMvc.perform(delete(BASE_URL + "/" + idInexistente).with(csrf()))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("Casos de Borda e Validações Extras")
    class CasosDeBorda {

        @Test
        @DisplayName("Deve retornar 400 Bad Request quando UUID malformado no path")
        void deveRetornar400QuandoUuidMalformado() throws Exception {
            mockMvc.perform(get(BASE_URL + "/uuid-invalido"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.erro").exists());
        }

        @Test
        @DisplayName("Deve retornar 415 Unsupported Media Type quando Content-Type inválido")
        void deveRetornar415QuandoContentTypeInvalido() throws Exception {
            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("não é json"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.status").value(415))
                    .andExpect(jsonPath("$.erro").exists());
        }

        @Test
        @DisplayName("Deve aceitar data no formato dd/MM/yyyy no JSON")
        void deveAceitarDataFormatoBrasileiro() throws Exception {
            String jsonComDataBrasileira = """
                    {
                        "nome": "Maria Silva",
                        "descricao": "Manicure",
                        "email": "maria@email.com",
                        "telefone": "11912345678",
                        "dataNascimento": "10/05/1990",
                        "sexo": "FEMININO",
                        "servicosIds": []
                    }
                    """;

            ProfissionalResponseDTO response = new ProfissionalResponseDTO(
                    UUID_FIXO, "Maria Silva", "Manicure", "maria@email.com", "11912345678",
                    DATA_NASCIMENTO_FIXA, Status.ATIVO, Sexo.FEMININO, DATA_CADASTRO_FIXA, DATA_ATUALIZACAO_FIXA, List.of()
            );
            when(service.cadastrar(any(ProfissionalRequestDTO.class))).thenReturn(response);

            mockMvc.perform(post(BASE_URL).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonComDataBrasileira))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.nome").value("Maria Silva"))
                    .andExpect(jsonPath("$.sexo").value("FEMININO"));
        }

        @Test
        @DisplayName("Deve retornar 405 Method Not Allowed para método não suportado")
        void deveRetornar405ParaMetodoNaoSuportado() throws Exception {
            mockMvc.perform(patch(BASE_URL).with(csrf()))
                    .andExpect(status().isMethodNotAllowed())
                    .andExpect(jsonPath("$.status").value(405));
        }
    }
}