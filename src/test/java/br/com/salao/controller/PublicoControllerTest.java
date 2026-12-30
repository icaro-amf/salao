package br.com.salao.controller;

import br.com.salao.dto.publico.ProfissionalPublicoDTO;
import br.com.salao.dto.publico.ServicoPublicoDTO;
import br.com.salao.enums.Sexo;
import br.com.salao.service.ProfissionalService;
import br.com.salao.service.ServicoService;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WithMockUser(roles = "ADMIN")
@WebMvcTest(PublicoController.class)
@Import(PublicoControllerTest.TestConfig.class)
class PublicoControllerTest {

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
    private ServicoService servicoService;

    @MockitoBean
    private ProfissionalService profissionalService;

    @Nested
    @DisplayName("GET /api/publico/servicos")
    class Servicos {

        @Test
        @DisplayName("Deve retornar 200 com a lista de serviços públicos")
        void deveRetornarServicos() throws Exception {
            ServicoPublicoDTO servico = new ServicoPublicoDTO(
                    UUID.randomUUID(),
                    "Corte Feminino",
                    "Corte e finalização com modelagem.",
                    60L,
                    new BigDecimal("80.00")
            );

            when(servicoService.listarPublicos()).thenReturn(List.of(servico));

            mockMvc.perform(get("/api/publico/servicos"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].nome").value("Corte Feminino"))
                    .andExpect(jsonPath("$[0].duracaoMinutos").value(60))
                    .andExpect(jsonPath("$[0].preco").value(80.0));

            verify(servicoService, times(1)).listarPublicos();
        }
    }

    @Nested
    @DisplayName("GET /api/publico/profissionais")
    class Profissionais {

        @Test
        @DisplayName("Deve retornar 200 com a lista de profissionais públicos sem dados sensíveis")
        void deveRetornarProfissionais() throws Exception {
            ProfissionalPublicoDTO profissional = new ProfissionalPublicoDTO(
                    UUID.randomUUID(),
                    "Maria Silva",
                    "Especialista em cortes e coloração.",
                    Sexo.FEMININO,
                    List.of("Corte Feminino", "Coloração")
            );

            when(profissionalService.listarPublicos()).thenReturn(List.of(profissional));

            mockMvc.perform(get("/api/publico/profissionais"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].nome").value("Maria Silva"))
                    .andExpect(jsonPath("$[0].sexo").value("FEMININO"))
                    .andExpect(jsonPath("$[0].servicos", hasSize(2)))
                    .andExpect(jsonPath("$[0].email").doesNotExist())
                    .andExpect(jsonPath("$[0].telefone").doesNotExist())
                    .andExpect(jsonPath("$[0].dataNascimento").doesNotExist());

            verify(profissionalService, times(1)).listarPublicos();
        }
    }
}