package br.com.spacovip.salao.service;

import br.com.spacovip.salao.domain.agendamento.Agendamento;
import br.com.spacovip.salao.domain.cliente.Cliente;
import br.com.spacovip.salao.domain.profissional.Profissional;
import br.com.spacovip.salao.domain.servico.Servico;
import br.com.spacovip.salao.dto.agendamento.AgendamentoRequestDTO;
import br.com.spacovip.salao.dto.agendamento.AgendamentoResponseDTO;
import br.com.spacovip.salao.dto.agendamento.AgendamentoStatusDTO;
import br.com.spacovip.salao.dto.agendamento.HorarioLivreDTO;
import br.com.spacovip.salao.enums.StatusAgendamento;
import br.com.spacovip.salao.enums.Status;
import br.com.spacovip.salao.enums.Sexo;
import br.com.spacovip.salao.exception.BusinessException;
import br.com.spacovip.salao.exception.ConflitoUnicidadeException;
import br.com.spacovip.salao.exception.ResourceNotFoundException;
import br.com.spacovip.salao.mapper.AgendamentoMapper;
import br.com.spacovip.salao.repository.AgendamentoRepository;
import br.com.spacovip.salao.repository.ClienteRepository;
import br.com.spacovip.salao.repository.ProfissionalRepository;
import br.com.spacovip.salao.repository.ServicoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AgendamentoServiceTest {

    @Mock
    private AgendamentoRepository repository;

    @Mock
    private AgendamentoMapper mapper;

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private ProfissionalRepository profissionalRepository;

    @Mock
    private ServicoRepository servicoRepository;

    @InjectMocks
    private AgendamentoService service;

    private static final LocalDateTime DATA_HORA_INICIO = LocalDateTime.now().plusDays(5).withMinute(0).withSecond(0).withNano(0);
    private static final LocalDateTime DATA_HORA_FIM = DATA_HORA_INICIO.plusMinutes(30);
    private static final UUID UUID_FIXO = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID CLIENTE_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID PROFISSIONAL_ID = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc");
    private static final UUID SERVICO_ID = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd");
    private static final LocalDate DATA_TESTE = LocalDate.of(2024, 12, 20);

    @Nested
    @DisplayName("Cadastrar Agendamento")
    class CadastrarAgendamento {

        @Test
        @DisplayName("Deve cadastrar agendamento com sucesso")
        void deveCadastrarAgendamentoComSucesso() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, DATA_HORA_INICIO, "Observação"
            );

            Cliente cliente = new Cliente();
            cliente.setId(CLIENTE_ID);
            cliente.setStatus(Status.ATIVO);

            Profissional profissional = mock(Profissional.class);
            when(profissional.getStatus()).thenReturn(Status.ATIVO);

            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setDuracaoMinutos(30L);
            servico.setStatus(Status.ATIVO);

            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setDataHoraInicio(DATA_HORA_INICIO);
            agendamento.setDataHoraFim(DATA_HORA_FIM);

            AgendamentoResponseDTO responseDTO = new AgendamentoResponseDTO(
                    UUID_FIXO, CLIENTE_ID, "Cliente Teste", PROFISSIONAL_ID, "Profissional Teste",
                    SERVICO_ID, "Serviço Teste", 30L, DATA_HORA_INICIO, DATA_HORA_FIM,
                    StatusAgendamento.AGENDADO, "Observação", null, null
            );

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));
            when(profissional.getServicos()).thenReturn(List.of(servico));
            when(servicoRepository.getReferenceById(SERVICO_ID)).thenReturn(servico);
            when(repository.existsByProfissionalIdAndDataHoraInicioLessThanAndDataHoraFimGreaterThanAndStatusNot(
                    any(), any(), any(), any())).thenReturn(false);
            when(mapper.toEntity(any(AgendamentoRequestDTO.class))).thenReturn(agendamento);
            when(repository.save(any(Agendamento.class))).thenReturn(agendamento);
            when(mapper.toResponse(any(Agendamento.class))).thenReturn(responseDTO);

            AgendamentoResponseDTO resultado = service.cadastrar(request);

            assertNotNull(resultado);
            assertEquals(UUID_FIXO, resultado.id());
            assertEquals(StatusAgendamento.AGENDADO, resultado.status());
            verify(repository, times(1)).save(any(Agendamento.class));
            verify(mapper, times(1)).toEntity(any(AgendamentoRequestDTO.class));
            verify(mapper, times(1)).toResponse(any(Agendamento.class));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando cliente não existe")
        void deveLancarExcecaoQuandoClienteNaoExiste() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, DATA_HORA_INICIO, null
            );

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.cadastrar(request));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando cliente inativo")
        void deveLancarExcecaoQuandoClienteInativo() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, DATA_HORA_INICIO, null
            );

            Cliente cliente = new Cliente();
            cliente.setId(CLIENTE_ID);
            cliente.setStatus(Status.INATIVO);

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));

            assertThrows(BusinessException.class, () -> service.cadastrar(request));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando profissional inativo")
        void deveLancarExcecaoQuandoProfissionalInativo() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, DATA_HORA_INICIO, null
            );

            Cliente cliente = new Cliente();
            cliente.setId(CLIENTE_ID);
            cliente.setStatus(Status.ATIVO);

            Profissional profissional = new Profissional();
            profissional.setId(PROFISSIONAL_ID);
            profissional.setStatus(Status.INATIVO);

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));

            assertThrows(BusinessException.class, () -> service.cadastrar(request));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando serviço inativo")
        void deveLancarExcecaoQuandoServicoInativo() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, DATA_HORA_INICIO, null
            );

            Cliente cliente = new Cliente();
            cliente.setId(CLIENTE_ID);
            cliente.setStatus(Status.ATIVO);

            Profissional profissional = new Profissional();
            profissional.setId(PROFISSIONAL_ID);
            profissional.setStatus(Status.ATIVO);

            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setStatus(Status.INATIVO);

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));

            assertThrows(BusinessException.class, () -> service.cadastrar(request));
        }

@Test
        @DisplayName("Deve lançar BusinessException quando profissional não realiza o serviço")
        void deveLancarExcecaoQuandoProfissionalNaoRealizaServico() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, DATA_HORA_INICIO, null
            );

            Cliente cliente = new Cliente();
            cliente.setId(CLIENTE_ID);
            cliente.setStatus(Status.ATIVO);

            Profissional profissional = mock(Profissional.class);
            when(profissional.getStatus()).thenReturn(Status.ATIVO);
            when(profissional.getServicos()).thenReturn(List.of());

            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setDuracaoMinutos(30L);
            servico.setStatus(Status.ATIVO);

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));
            when(servicoRepository.getReferenceById(SERVICO_ID)).thenReturn(servico);
            when(repository.existsByProfissionalIdAndDataHoraInicioLessThanAndDataHoraFimGreaterThanAndStatusNot(
                    any(), any(), any(), any())).thenReturn(false);

            assertThrows(BusinessException.class, () -> service.cadastrar(request));
        }

@Test
        @DisplayName("Deve lançar BusinessException quando antecedência menor que 1 hora")
        void deveLancarExcecaoQuandoAntecedenciaMenorQueUmaHora() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, LocalDateTime.now().plusMinutes(30), null
            );

            Cliente cliente = new Cliente();
            cliente.setId(CLIENTE_ID);
            cliente.setStatus(Status.ATIVO);

            Profissional profissional = new Profissional();
            profissional.setId(PROFISSIONAL_ID);
            profissional.setStatus(Status.ATIVO);

            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setDuracaoMinutos(30L);
            servico.setStatus(Status.ATIVO);

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));

            assertThrows(BusinessException.class, () -> service.cadastrar(request));
        }

        @Test
        @DisplayName("Deve lançar ConflitoUnicidadeException quando profissional já tem agendamento no horário")
        void deveLancarExcecaoQuandoProfissionalJaTemAgendamentoNoHorario() {
            AgendamentoRequestDTO request = new AgendamentoRequestDTO(
                    CLIENTE_ID, PROFISSIONAL_ID, SERVICO_ID, DATA_HORA_INICIO, null
            );

            Cliente cliente = new Cliente();
            cliente.setId(CLIENTE_ID);
            cliente.setStatus(Status.ATIVO);

            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setDuracaoMinutos(30L);
            servico.setStatus(Status.ATIVO);

            Profissional profissional = mock(Profissional.class);
            when(profissional.getStatus()).thenReturn(Status.ATIVO);

            when(clienteRepository.findById(CLIENTE_ID)).thenReturn(Optional.of(cliente));
            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));
            when(servicoRepository.getReferenceById(SERVICO_ID)).thenReturn(servico);
            when(repository.existsByProfissionalIdAndDataHoraInicioLessThanAndDataHoraFimGreaterThanAndStatusNot(
                    any(), any(), any(), any())).thenReturn(true);

            assertThrows(ConflitoUnicidadeException.class, () -> service.cadastrar(request));
        }
    }

    @Nested
    @DisplayName("Buscar Agendamento por ID")
    class BuscarAgendamentoPorId {

        @Test
        @DisplayName("Deve retornar agendamento quando ID existe")
        void deveRetornarAgendamentoQuandoIdExiste() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setDataHoraInicio(DATA_HORA_INICIO);
            agendamento.setStatus(StatusAgendamento.AGENDADO);

            AgendamentoResponseDTO responseDTO = new AgendamentoResponseDTO(
                    UUID_FIXO, CLIENTE_ID, "Cliente Teste", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"), "Profissional Teste",
                    UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"), "Serviço Teste", 30L,
                    DATA_HORA_INICIO, LocalDateTime.of(2024, 12, 20, 10, 30),
                    StatusAgendamento.AGENDADO, null, null, null
            );

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));
            when(mapper.toResponse(agendamento)).thenReturn(responseDTO);

            AgendamentoResponseDTO resultado = service.buscarPorId(UUID_FIXO);

            assertNotNull(resultado);
            assertEquals(UUID_FIXO, resultado.id());
            assertEquals(StatusAgendamento.AGENDADO, resultado.status());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando ID não existe")
        void deveLancarExcecaoQuandoIdNaoExiste() {
            UUID idInexistente = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee");
            when(repository.findById(idInexistente)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.buscarPorId(idInexistente));
        }
    }

    @Nested
    @DisplayName("Listar Agendamentos")
    class ListarAgendamentos {

        @Test
        @DisplayName("Deve retornar página mapeada com agendamentos")
        void deveRetornarPaginaMapeadaComAgendamentos() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setDataHoraInicio(DATA_HORA_INICIO);
            agendamento.setStatus(StatusAgendamento.AGENDADO);

            AgendamentoResponseDTO responseDTO = new AgendamentoResponseDTO(
                    UUID_FIXO, CLIENTE_ID, "Cliente Teste", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"), "Profissional Teste",
                    UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"), "Serviço Teste", 30L,
                    DATA_HORA_INICIO, DATA_HORA_FIM, StatusAgendamento.AGENDADO, null, null, null
            );

            Page<Agendamento> page = new PageImpl<>(List.of(agendamento));
            when(repository.findAll(any(Pageable.class))).thenReturn(page);
            when(mapper.toResponse(agendamento)).thenReturn(responseDTO);

            Page<AgendamentoResponseDTO> resultado = service.buscarTodos(Pageable.unpaged(), null, null, null, null, null);

            assertNotNull(resultado);
            assertEquals(1, resultado.getTotalElements());
        }

        @Test
        @DisplayName("Deve retornar página vazia quando não há agendamentos")
        void deveRetornarPaginaVaziaQuandoNaoHaAgendamentos() {
            Page<Agendamento> pageVazia = Page.empty();
            when(repository.findAll(any(Pageable.class))).thenReturn(pageVazia);

            Page<AgendamentoResponseDTO> resultado = service.buscarTodos(Pageable.unpaged(), null, null, null, null, null);

            assertNotNull(resultado);
            assertTrue(resultado.getContent().isEmpty());
        }
    }

    @Nested
    @DisplayName("Atualizar Status")
    class AtualizarStatus {

        @Test
        @DisplayName("Deve atualizar status de AGENDADO para CONFIRMADO")
        void deveAtualizarStatusDeAgendadoParaConfirmado() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.AGENDADO);

            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.CONFIRMADO);
            AgendamentoResponseDTO responseDTO = new AgendamentoResponseDTO(
                    UUID_FIXO, CLIENTE_ID, "Cliente Teste", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"), "Profissional Teste",
                    UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"), "Serviço Teste", 30L,
                    DATA_HORA_INICIO, DATA_HORA_FIM, StatusAgendamento.CONFIRMADO, null, null, null
            );

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));
            when(repository.save(any(Agendamento.class))).thenReturn(agendamento);
            when(mapper.toResponse(agendamento)).thenReturn(responseDTO);

            AgendamentoResponseDTO resultado = service.atualizarStatus(UUID_FIXO, request);

            assertNotNull(resultado);
            assertEquals(StatusAgendamento.CONFIRMADO, resultado.status());
            verify(repository, times(1)).save(any(Agendamento.class));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando transição inválida")
        void deveLancarExcecaoQuandoTransicaoInvalida() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.AGENDADO);

            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.CONCLUIDO);

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));

            assertThrows(BusinessException.class, () -> service.atualizarStatus(UUID_FIXO, request));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando status já é o mesmo")
        void deveLancarExcecaoQuandoStatusIgual() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.AGENDADO);

            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.AGENDADO);

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));

            assertThrows(BusinessException.class, () -> service.atualizarStatus(UUID_FIXO, request));
        }

        @Test
        @DisplayName("Deve atualizar status de CONFIRMADO para EM_ANDAMENTO")
        void deveAtualizarStatusDeConfirmadoParaEmAndamento() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.CONFIRMADO);

            AgendamentoResponseDTO responseDTO = new AgendamentoResponseDTO(
                    UUID_FIXO, CLIENTE_ID, "Cliente Teste", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"), "Profissional Teste",
                    UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"), "Serviço Teste", 30L,
                    DATA_HORA_INICIO, DATA_HORA_FIM, StatusAgendamento.EM_ANDAMENTO, null, null, null
            );

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));
            when(repository.save(any(Agendamento.class))).thenReturn(agendamento);
            when(mapper.toResponse(agendamento)).thenReturn(responseDTO);

            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.EM_ANDAMENTO);
            AgendamentoResponseDTO resultado = service.atualizarStatus(UUID_FIXO, request);

            assertNotNull(resultado);
            assertEquals(StatusAgendamento.EM_ANDAMENTO, resultado.status());
        }

        @Test
        @DisplayName("Deve atualizar status de EM_ANDAMENTO para CONCLUIDO")
        void deveAtualizarStatusDeEmAndamentoParaConcluido() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.EM_ANDAMENTO);

            AgendamentoResponseDTO responseDTO = new AgendamentoResponseDTO(
                    UUID_FIXO, CLIENTE_ID, "Cliente Teste", UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc"), "Profissional Teste",
                    UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd"), "Serviço Teste", 30L,
                    DATA_HORA_INICIO, DATA_HORA_FIM, StatusAgendamento.CONCLUIDO, null, null, null
            );

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));
            when(repository.save(any(Agendamento.class))).thenReturn(agendamento);
            when(mapper.toResponse(agendamento)).thenReturn(responseDTO);

            AgendamentoStatusDTO request = new AgendamentoStatusDTO(StatusAgendamento.CONCLUIDO);
            AgendamentoResponseDTO resultado = service.atualizarStatus(UUID_FIXO, request);

            assertNotNull(resultado);
            assertEquals(StatusAgendamento.CONCLUIDO, resultado.status());
        }
    }

    @Nested
    @DisplayName("Cancelar Agendamento")
    class CancelarAgendamento {

        @Test
        @DisplayName("Deve cancelar agendamento com sucesso")
        void deveCancelarAgendamentoComSucesso() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.AGENDADO);

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));

            service.cancelar(UUID_FIXO);

            assertEquals(StatusAgendamento.CANCELADO, agendamento.getStatus());
            verify(repository, times(1)).save(agendamento);
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando já cancelado")
        void deveLancarExcecaoQuandoJaCancelado() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.CANCELADO);

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));

            assertThrows(BusinessException.class, () -> service.cancelar(UUID_FIXO));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando concluído")
        void deveLancarExcecaoQuandoConcluido() {
            Agendamento agendamento = new Agendamento();
            agendamento.setId(UUID_FIXO);
            agendamento.setStatus(StatusAgendamento.CONCLUIDO);

            when(repository.findById(UUID_FIXO)).thenReturn(Optional.of(agendamento));

            assertThrows(BusinessException.class, () -> service.cancelar(UUID_FIXO));
        }
    }

    @Nested
    @DisplayName("Horários Livres")
    class HorariosLivres {

        @Test
        @DisplayName("Deve retornar horários livres para profissional")
        void deveRetornarHorariosLivresParaProfissional() {
            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setDuracaoMinutos(30L);
            servico.setStatus(Status.ATIVO);

            Profissional profissional = mock(Profissional.class);
            when(profissional.getStatus()).thenReturn(Status.ATIVO);
            when(profissional.getServicos()).thenReturn(List.of(servico));

            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));
            when(repository.findByProfissionalIdAndDataHoraInicioBetweenOrderByDataHoraInicioAsc(
                    eq(PROFISSIONAL_ID), any(LocalDateTime.class), any(LocalDateTime.class), eq(StatusAgendamento.CANCELADO)))
                    .thenReturn(List.of());

            List<HorarioLivreDTO> resultado = service.buscarHorariosLivres(PROFISSIONAL_ID, DATA_TESTE, SERVICO_ID);

            assertNotNull(resultado);
            assertTrue(resultado.size() > 0);
        }

        @Test
        @DisplayName("Deve manter horários anteriores ao primeiro agendamento do dia")
        void deveManterHorariosAnterioresAoPrimeiroAgendamento() {
            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setDuracaoMinutos(30L);
            servico.setStatus(Status.ATIVO);

            Profissional profissional = mock(Profissional.class);
            when(profissional.getStatus()).thenReturn(Status.ATIVO);
            when(profissional.getServicos()).thenReturn(List.of(servico));

            Agendamento agendamento = new Agendamento();
            agendamento.setDataHoraInicio(DATA_TESTE.atTime(14, 30));
            agendamento.setDataHoraFim(DATA_TESTE.atTime(15, 0));

            Cliente cliente = new Cliente();
            cliente.setNome("Cliente Teste");
            agendamento.setCliente(cliente);
            agendamento.setServico(servico);
            agendamento.setProfissional(profissional);

            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));
            when(repository.findByProfissionalIdAndDataHoraInicioBetweenOrderByDataHoraInicioAsc(
                    eq(PROFISSIONAL_ID), any(LocalDateTime.class), any(LocalDateTime.class), eq(StatusAgendamento.CANCELADO)))
                    .thenReturn(List.of(agendamento));

            List<HorarioLivreDTO> resultado = service.buscarHorariosLivres(PROFISSIONAL_ID, DATA_TESTE, SERVICO_ID);

            assertNotNull(resultado);
            assertTrue(resultado.stream().anyMatch(h -> h.inicio().equals(DATA_TESTE.atTime(8, 0)) && h.livre()),
                    "Deveria existir slot livre de 08:00-08:30 antes do agendamento de 14:30");
            assertTrue(resultado.stream().anyMatch(h -> h.inicio().equals(DATA_TESTE.atTime(14, 0)) && h.livre()),
                    "Deveria existir slot livre de 14:00-14:30 imediatamente antes do agendamento de 14:30");
            assertTrue(resultado.stream().anyMatch(h -> h.inicio().equals(DATA_TESTE.atTime(14, 30)) && !h.livre()),
                    "Deveria existir slot ocupado de 14:30-15:00 sobrepondo o agendamento");
            assertTrue(resultado.stream().anyMatch(h -> !h.livre() && "Cliente Teste".equals(h.clienteNome())),
                    "Slot ocupado deveria trazer informações do agendamento");
        }

        @Test
        @DisplayName("Deve ocultar slots livres vencidos de hoje e manter ocupados")
        void deveOcultarSlotsLivresVencidosDeHoje() {
            Servico servico = new Servico();
            servico.setId(SERVICO_ID);
            servico.setDuracaoMinutos(30L);
            servico.setStatus(Status.ATIVO);

            Profissional profissional = mock(Profissional.class);
            when(profissional.getStatus()).thenReturn(Status.ATIVO);
            when(profissional.getServicos()).thenReturn(List.of(servico));

            LocalDate hoje = LocalDate.now();

            Agendamento agendamento = new Agendamento();
            agendamento.setDataHoraInicio(hoje.atTime(10, 0));
            agendamento.setDataHoraFim(hoje.atTime(10, 30));

            Cliente cliente = new Cliente();
            cliente.setNome("Cliente Teste");
            agendamento.setCliente(cliente);
            agendamento.setServico(servico);
            agendamento.setProfissional(profissional);

            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.of(servico));
            when(repository.findByProfissionalIdAndDataHoraInicioBetweenOrderByDataHoraInicioAsc(
                    eq(PROFISSIONAL_ID), any(LocalDateTime.class), any(LocalDateTime.class), eq(StatusAgendamento.CANCELADO)))
                    .thenReturn(List.of(agendamento));

            List<HorarioLivreDTO> resultado = service.buscarHorariosLivres(PROFISSIONAL_ID, hoje, SERVICO_ID);

            assertNotNull(resultado);
            assertTrue(resultado.stream().anyMatch(h -> !h.livre() && h.inicio().equals(hoje.atTime(10, 0))),
                    "Slot ocupado de hoje deveria permanecer visível");
            assertTrue(resultado.stream().anyMatch(h -> !h.livre() && "Cliente Teste".equals(h.clienteNome())),
                    "Slot ocupado de hoje deveria trazer informações do agendamento");
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando profissional não existe")
        void deveLancarExcecaoQuandoProfissionalNaoExiste() {
            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.buscarHorariosLivres(PROFISSIONAL_ID, DATA_TESTE, SERVICO_ID));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando serviço não existe")
        void deveLancarExcecaoQuandoServicoNaoExiste() {
            Profissional profissional = new Profissional();
            profissional.setId(PROFISSIONAL_ID);
            profissional.setStatus(Status.ATIVO);

            when(profissionalRepository.findById(PROFISSIONAL_ID)).thenReturn(Optional.of(profissional));
            when(servicoRepository.findById(SERVICO_ID)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.buscarHorariosLivres(PROFISSIONAL_ID, DATA_TESTE, SERVICO_ID));
        }
    }
}