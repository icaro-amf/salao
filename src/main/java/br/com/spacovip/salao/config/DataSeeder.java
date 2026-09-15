package br.com.spacovip.salao.config;

import br.com.spacovip.salao.domain.agendamento.Agendamento;
import br.com.spacovip.salao.domain.servico.Servico;
import br.com.spacovip.salao.dto.agendamento.AgendamentoRequestDTO;
import br.com.spacovip.salao.dto.agendamento.AgendamentoStatusDTO;
import br.com.spacovip.salao.dto.cliente.ClienteRequestDTO;
import br.com.spacovip.salao.dto.cliente.ClienteResponseDTO;
import br.com.spacovip.salao.dto.profissional.ProfissionalRequestDTO;
import br.com.spacovip.salao.dto.profissional.ProfissionalResponseDTO;
import br.com.spacovip.salao.dto.servico.ServicoRequestDTO;
import br.com.spacovip.salao.dto.servico.ServicoResponseDTO;
import br.com.spacovip.salao.enums.Sexo;
import br.com.spacovip.salao.enums.StatusAgendamento;
import br.com.spacovip.salao.repository.AgendamentoRepository;
import br.com.spacovip.salao.repository.ClienteRepository;
import br.com.spacovip.salao.repository.ProfissionalRepository;
import br.com.spacovip.salao.repository.ServicoRepository;
import br.com.spacovip.salao.service.AgendamentoService;
import br.com.spacovip.salao.service.ClienteService;
import br.com.spacovip.salao.service.ProfissionalService;
import br.com.spacovip.salao.service.ServicoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@Profile("seed")
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final ClienteService clienteService;
    private final ProfissionalService profissionalService;
    private final ServicoService servicoService;
    private final AgendamentoService agendamentoService;
    private final ClienteRepository clienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final ServicoRepository servicoRepository;
    private final AgendamentoRepository agendamentoRepository;

    @Override
    @Transactional
    public void run(String... args) {
        if (clienteRepository.count() > 0 || profissionalRepository.count() > 0 || servicoRepository.count() > 0) {
            log.info("Seed ignorado: o banco de dados já contém dados.");
            return;
        }

        log.info("Iniciando seed de dados fictícios...");

        ServicoIds servicos = semearServicos();
        ProfissionalIds profissionais = semearProfissionais(servicos);
        ClienteIds clientes = semearClientes();
        semearAgendamentos(servicos, profissionais, clientes);

        log.info("Seed concluído: {} serviços, {} profissionais, {} clientes, {} agendamentos.",
                servicoRepository.count(), profissionalRepository.count(),
                clienteRepository.count(), agendamentoRepository.count());
    }

    private ServicoIds semearServicos() {
        UUID corteFeminino = servicoService.cadastrar(new ServicoRequestDTO(
                "Corte Feminino", "Corte, lavagem e finalização personalizados.", 60L, new BigDecimal("80.00"))).id();
        UUID corteMasculino = servicoService.cadastrar(new ServicoRequestDTO(
                "Corte Masculino", "Corte com máquina e tesoura, com finalização.", 45L, new BigDecimal("50.00"))).id();
        UUID coloracao = servicoService.cadastrar(new ServicoRequestDTO(
                "Coloração", "Colorimetria e aplicação com produtos de alta qualidade.", 120L, new BigDecimal("180.00"))).id();
        UUID escova = servicoService.cadastrar(new ServicoRequestDTO(
                "Escova Modelada", "Escova e finalização para todas as ocasiões.", 40L, new BigDecimal("60.00"))).id();
        UUID manicure = servicoService.cadastrar(new ServicoRequestDTO(
                "Manicure", "Cuidado completo com as unhas das mãos.", 40L, new BigDecimal("45.00"))).id();
        UUID sobrancelha = servicoService.cadastrar(new ServicoRequestDTO(
                "Sobrancelha", "Design e correção de sobrancelhas.", 30L, new BigDecimal("35.00"))).id();

        return new ServicoIds(corteFeminino, corteMasculino, coloracao, escova, manicure, sobrancelha);
    }

    private ProfissionalIds semearProfissionais(ServicoIds servicos) {
        UUID ana = profissionalService.cadastrar(new ProfissionalRequestDTO(
                "Ana Souza", "Cabeleireira", "ana.souza@spacovip.com.br", "31987654321",
                LocalDate.of(1990, 5, 12), Sexo.FEMININO,
                List.of(servicos.corteFeminino, servicos.coloracao, servicos.escova))).id();
        UUID marcos = profissionalService.cadastrar(new ProfissionalRequestDTO(
                "Marcos Oliveira", "Barbeiro", "marcos.oliveira@spacovip.com.br", "31976543210",
                LocalDate.of(1988, 3, 15), Sexo.MASCULINO,
                List.of(servicos.corteMasculino, servicos.sobrancelha))).id();
        UUID fernanda = profissionalService.cadastrar(new ProfissionalRequestDTO(
                "Fernanda Lima", "Esteticista", "fernanda.lima@spacovip.com.br", "31965432109",
                LocalDate.of(1995, 11, 22), Sexo.FEMININO,
                List.of(servicos.manicure, servicos.sobrancelha))).id();

        return new ProfissionalIds(ana, marcos, fernanda);
    }

    private ClienteIds semearClientes() {
        UUID maria = clienteService.cadastrar(new ClienteRequestDTO(
                "Maria Silva", "maria.silva@email.com", "31911112222",
                LocalDate.of(1992, 4, 10), Sexo.FEMININO)).id();
        UUID joao = clienteService.cadastrar(new ClienteRequestDTO(
                "João Pereira", "joao.pereira@email.com", "31922223333",
                LocalDate.of(1985, 9, 25), Sexo.MASCULINO)).id();
        UUID paula = clienteService.cadastrar(new ClienteRequestDTO(
                "Paula Santos", "paula.santos@email.com", "31933334444",
                LocalDate.of(1998, 1, 3), Sexo.FEMININO)).id();
        UUID carlos = clienteService.cadastrar(new ClienteRequestDTO(
                "Carlos Almeida", "carlos.almeida@email.com", "31944445555",
                LocalDate.of(1990, 7, 17), Sexo.MASCULINO)).id();
        UUID beatriz = clienteService.cadastrar(new ClienteRequestDTO(
                "Beatriz Costa", "beatriz.costa@email.com", "31955556666",
                LocalDate.of(1999, 12, 30), Sexo.FEMININO)).id();
        UUID lucas = clienteService.cadastrar(new ClienteRequestDTO(
                "Lucas Rocha", "lucas.rocha@email.com", "31966667777",
                LocalDate.of(1987, 2, 8), Sexo.MASCULINO)).id();

        return new ClienteIds(maria, joao, paula, carlos, beatriz, lucas);
    }

    private void semearAgendamentos(ServicoIds servicos, ProfissionalIds profissionais, ClienteIds clientes) {
        semearAgendamentosPassados(servicos, profissionais, clientes);
        semearAgendamentosFuturos(servicos, profissionais, clientes);
    }

    private void semearAgendamentosPassados(ServicoIds servicos, ProfissionalIds profissionais, ClienteIds clientes) {
        LocalDateTime concluido1 = diaUtilPassado(4, 14);
        LocalDateTime concluido2 = diaUtilPassado(4, 15);
        LocalDateTime cancelado = diaUtilPassado(6, 10);

        agendamentoRepository.save(montarAgendamentoPassado(
                clientes.maria, profissionais.ana, servicos.corteFeminino, concluido1,
                "Corte e escova para evento.", StatusAgendamento.CONCLUIDO));
        agendamentoRepository.save(montarAgendamentoPassado(
                clientes.joao, profissionais.marcos, servicos.corteMasculino, concluido2,
                null, StatusAgendamento.CONCLUIDO));
        agendamentoRepository.save(montarAgendamentoPassado(
                clientes.paula, profissionais.fernanda, servicos.manicure, cancelado,
                "Cliente desmarcou", StatusAgendamento.CANCELADO));

        marcarUltimoAgendamento(clientes.maria, concluido1);
        marcarUltimoAgendamento(clientes.joao, concluido2);
        marcarUltimoAgendamento(clientes.paula, cancelado);
    }

    private void semearAgendamentosFuturos(ServicoIds servicos, ProfissionalIds profissionais, ClienteIds clientes) {
        UUID c1 = agendamentoService.cadastrar(new AgendamentoRequestDTO(
                clientes.beatriz, profissionais.ana, servicos.coloracao, proximoDiaUtil(1, 9),
                "Coloração para evento")).id();
        agendamentoService.cadastrar(new AgendamentoRequestDTO(
                clientes.carlos, profissionais.marcos, servicos.corteMasculino, proximoDiaUtil(1, 14), null));
        agendamentoService.cadastrar(new AgendamentoRequestDTO(
                clientes.maria, profissionais.fernanda, servicos.sobrancelha, proximoDiaUtil(2, 10), null));

        UUID co1 = agendamentoService.cadastrar(new AgendamentoRequestDTO(
                clientes.paula, profissionais.ana, servicos.escova, proximoDiaUtil(2, 15), null)).id();
        UUID co2 = agendamentoService.cadastrar(new AgendamentoRequestDTO(
                clientes.lucas, profissionais.marcos, servicos.sobrancelha, proximoDiaUtil(3, 11), null)).id();

        agendamentoService.atualizarStatus(co1, new AgendamentoStatusDTO(StatusAgendamento.CONFIRMADO));
        agendamentoService.atualizarStatus(co2, new AgendamentoStatusDTO(StatusAgendamento.CONFIRMADO));
    }

    private Agendamento montarAgendamentoPassado(UUID clienteId, UUID profissionalId, UUID servicoId,
                                                 LocalDateTime inicio, String observacoes, StatusAgendamento status) {
        Agendamento agendamento = new Agendamento();
        Servico servico = servicoRepository.getReferenceById(servicoId);
        agendamento.setCliente(clienteRepository.getReferenceById(clienteId));
        agendamento.setProfissional(profissionalRepository.getReferenceById(profissionalId));
        agendamento.setServico(servico);
        agendamento.setDataHoraInicio(inicio);
        agendamento.setDataHoraFim(inicio.plusMinutes(servico.getDuracaoMinutos()));
        agendamento.setStatus(status);
        agendamento.setObservacoes(observacoes);
        return agendamento;
    }

    private void marcarUltimoAgendamento(UUID clienteId, LocalDateTime data) {
        clienteRepository.findById(clienteId).ifPresent(cliente -> {
            cliente.setUltimoAgendamento(data);
            clienteRepository.save(cliente);
        });
    }

    private LocalDateTime proximoDiaUtil(int diasAmais, int hora) {
        LocalDate dia = LocalDate.now().plusDays(diasAmais);
        while (dia.getDayOfWeek() == DayOfWeek.SUNDAY) {
            dia = dia.plusDays(1);
        }
        return LocalDateTime.of(dia, LocalTime.of(hora, 0));
    }

    private LocalDateTime diaUtilPassado(int diasAtras, int hora) {
        LocalDate dia = LocalDate.now().minusDays(diasAtras);
        while (dia.getDayOfWeek() == DayOfWeek.SUNDAY) {
            dia = dia.minusDays(1);
        }
        return LocalDateTime.of(dia, LocalTime.of(hora, 0));
    }

    private record ServicoIds(UUID corteFeminino, UUID corteMasculino, UUID coloracao,
                              UUID escova, UUID manicure, UUID sobrancelha) {
    }

    private record ProfissionalIds(UUID ana, UUID marcos, UUID fernanda) {
    }

    private record ClienteIds(UUID maria, UUID joao, UUID paula, UUID carlos, UUID beatriz, UUID lucas) {
    }
}