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
import br.com.spacovip.salao.exception.ConflitoUnicidadeException;
import br.com.spacovip.salao.exception.ResourceNotFoundException;
import br.com.spacovip.salao.exception.BusinessException;
import br.com.spacovip.salao.mapper.AgendamentoMapper;
import br.com.spacovip.salao.repository.AgendamentoRepository;
import br.com.spacovip.salao.repository.ClienteRepository;
import br.com.spacovip.salao.repository.ProfissionalRepository;
import br.com.spacovip.salao.repository.ServicoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AgendamentoService {

    private final AgendamentoRepository repository;
    private final AgendamentoMapper mapper;
    private final ClienteRepository clienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final ServicoRepository servicoRepository;

    @Transactional
    public AgendamentoResponseDTO cadastrar(AgendamentoRequestDTO request) {
        log.info("Iniciando cadastro de agendamento para cliente: {}", request.clienteId());

        validarCadastro(request);

        Agendamento agendamento = mapper.toEntity(request);
        Agendamento agendamentoSalvo = repository.save(agendamento);

        atualizarUltimoAgendamentoClienteInterno(request.clienteId(), request.dataHoraInicio());

        log.info("Agendamento cadastrado com sucesso. ID: {}", agendamentoSalvo.getId());
        return mapper.toResponse(agendamentoSalvo);
    }

    private void validarCadastro(AgendamentoRequestDTO request) {
        Cliente cliente = clienteRepository.findById(request.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado com o ID: " + request.clienteId()));
        if (cliente.getStatus() != Status.ATIVO) {
            throw new BusinessException("Cliente não está ativo");
        }

        Profissional profissional = profissionalRepository.findById(request.profissionalId())
                .orElseThrow(() -> new ResourceNotFoundException("Profissional não encontrado com o ID: " + request.profissionalId()));
        if (profissional.getStatus() != Status.ATIVO) {
            throw new BusinessException("Profissional não está ativo");
        }

        Servico servico = servicoRepository.findById(request.servicoId())
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado com o ID: " + request.servicoId()));
        if (servico.getStatus() != Status.ATIVO) {
            throw new BusinessException("Serviço não está ativo");
        }

        if (request.dataHoraInicio().isBefore(LocalDateTime.now().plusHours(1))) {
            throw new BusinessException("Agendamento deve ser feito com no mínimo 1 hora de antecedência");
        }

        LocalDate dataAgendamento = request.dataHoraInicio().toLocalDate();
        LocalDate dataLimite = calcularDataLimite();
        if (dataAgendamento.isAfter(dataLimite)) {
            throw new BusinessException("Agendamento fora da janela permitida. Só é possível agendar até " + dataLimite);
        }

        LocalDateTime fim = request.dataHoraInicio().plusMinutes(servicoRepository.getReferenceById(request.servicoId()).getDuracaoMinutos());

        if (repository.existsByProfissionalIdAndDataHoraInicioLessThanAndDataHoraFimGreaterThanAndStatusNot(
                request.profissionalId(),
                fim,
                request.dataHoraInicio(),
                StatusAgendamento.CANCELADO)) {
            throw new ConflitoUnicidadeException("Profissional já possui agendamento neste horário");
        }

        if (!profissional.getServicos().contains(servico)) {
            throw new BusinessException("Profissional não realiza este serviço");
        }
    }

    private LocalDate calcularDataLimite() {
        LocalDate hoje = LocalDate.now();
        YearMonth mesAtual = YearMonth.of(hoje.getYear(), hoje.getMonthValue());
        int diasRestantes = mesAtual.lengthOfMonth() - hoje.getDayOfMonth();
        if (diasRestantes > 10) {
            return mesAtual.atEndOfMonth();
        }
        return mesAtual.plusMonths(1).atEndOfMonth();
    }

    @Transactional(readOnly = true)
    public AgendamentoResponseDTO buscarPorId(UUID id) {
        log.info("Buscando agendamento com ID: {}", id);
        Agendamento agendamento = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agendamento não encontrado com o ID: " + id));
        return mapper.toResponse(agendamento);
    }

    @Transactional(readOnly = true)
    public Page<AgendamentoResponseDTO> buscarTodos(Pageable paginacao,
                                                     UUID clienteId,
                                                     UUID profissionalId,
                                                     StatusAgendamento status,
                                                     LocalDate dataInicio,
                                                     LocalDate dataFim) {
        log.info("Buscando agendamentos com paginação e filtros");

        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(LocalTime.MAX) : null;

        Page<Agendamento> pagina;

        if (clienteId != null && profissionalId != null && status != null && inicio != null && fim != null) {
            pagina = repository.findByClienteIdAndProfissionalIdAndStatusAndDataHoraInicioBetween(
                    clienteId, profissionalId, status, inicio, fim, paginacao);
        } else if (clienteId != null && profissionalId != null && status != null) {
            pagina = repository.findByClienteIdAndProfissionalIdAndStatus(
                    clienteId, profissionalId, status, paginacao);
        } else if (clienteId != null && profissionalId != null && inicio != null && fim != null) {
            pagina = repository.findByClienteIdAndProfissionalIdAndDataHoraInicioBetween(
                    clienteId, profissionalId, inicio, fim, paginacao);
        } else if (clienteId != null && profissionalId != null) {
            pagina = repository.findByClienteIdAndProfissionalId(clienteId, profissionalId, paginacao);
        } else if (clienteId != null && status != null && inicio != null && fim != null) {
            pagina = repository.findByClienteIdAndStatusAndDataHoraInicioBetween(
                    clienteId, status, inicio, fim, paginacao);
        } else if (clienteId != null && status != null) {
            pagina = repository.findByClienteIdAndStatus(clienteId, status, paginacao);
        } else if (profissionalId != null && status != null && inicio != null && fim != null) {
            pagina = repository.findByProfissionalIdAndStatusAndDataHoraInicioBetween(
                    profissionalId, status, inicio, fim, paginacao);
        } else if (profissionalId != null && status != null) {
            pagina = repository.findByProfissionalIdAndStatus(profissionalId, status, paginacao);
        } else if (clienteId != null && inicio != null && fim != null) {
            pagina = repository.findByClienteIdAndDataHoraInicioBetween(
                    clienteId, inicio, fim, paginacao);
        } else if (clienteId != null) {
            pagina = repository.findByClienteId(clienteId, paginacao);
        } else if (profissionalId != null && inicio != null && fim != null) {
            pagina = repository.findByProfissionalIdAndDataHoraInicioBetween(
                    profissionalId, inicio, fim, paginacao);
        } else if (profissionalId != null) {
            pagina = repository.findByProfissionalId(profissionalId, paginacao);
        } else if (status != null && inicio != null && fim != null) {
            pagina = repository.findByStatusAndDataHoraInicioBetween(
                    status, inicio, fim, paginacao);
        } else if (status != null) {
            pagina = repository.findByStatus(status, paginacao);
        } else if (inicio != null && fim != null) {
            pagina = repository.findByDataHoraInicioBetween(inicio, fim, paginacao);
        } else {
            pagina = repository.findAll(paginacao);
        }

        return pagina.map(mapper::toResponse);
    }

    @Transactional
    public AgendamentoResponseDTO atualizarStatus(UUID id, AgendamentoStatusDTO request) {
        log.info("Atualizando status do agendamento {} para {}", id, request.status());

        Agendamento agendamento = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agendamento não encontrado com o ID: " + id));

        validarTransicaoStatus(agendamento.getStatus(), request.status());

        agendamento.setStatus(request.status());
        Agendamento atualizado = repository.save(agendamento);

        log.info("Status do agendamento {} atualizado para {}", id, request.status());
        return mapper.toResponse(atualizado);
    }

    private void validarTransicaoStatus(StatusAgendamento atual, StatusAgendamento novo) {
        if (atual == novo) {
            throw new BusinessException("Status já é " + atual);
        }

        switch (atual) {
            case AGENDADO:
                if (novo != StatusAgendamento.CONFIRMADO && novo != StatusAgendamento.CANCELADO) {
                    throw new BusinessException("Transição inválida: de AGENDADO apenas para CONFIRMADO ou CANCELADO");
                }
                break;
            case CONFIRMADO:
                if (novo != StatusAgendamento.EM_ANDAMENTO && novo != StatusAgendamento.CANCELADO) {
                    throw new BusinessException("Transição inválida: de CONFIRMADO apenas para EM_ANDAMENTO ou CANCELADO");
                }
                break;
            case EM_ANDAMENTO:
                if (novo != StatusAgendamento.CONCLUIDO && novo != StatusAgendamento.CANCELADO && novo != StatusAgendamento.NAO_COMPARECEU) {
                    throw new BusinessException("Transição inválida: de EM_ANDAMENTO apenas para CONCLUIDO, CANCELADO ou NAO_COMPARECEU");
                }
                break;
            case CONCLUIDO, CANCELADO, NAO_COMPARECEU:
                throw new BusinessException("Não é possível alterar status de agendamento " + atual);
        }
    }

    @Transactional
    public void cancelar(UUID id) {
        log.info("Cancelando agendamento com ID: {}", id);
        Agendamento agendamento = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Agendamento não encontrado com o ID: " + id));

        if (agendamento.getStatus() == StatusAgendamento.CANCELADO) {
            throw new BusinessException("Agendamento já está cancelado");
        }

        if (agendamento.getStatus() == StatusAgendamento.CONCLUIDO || agendamento.getStatus() == StatusAgendamento.NAO_COMPARECEU) {
            throw new BusinessException("Não é possível cancelar agendamento " + agendamento.getStatus());
        }

        agendamento.setStatus(StatusAgendamento.CANCELADO);
        repository.save(agendamento);
        log.info("Agendamento cancelado com sucesso. ID: {}", id);
    }

    @Transactional(readOnly = true)
    public List<HorarioLivreDTO> buscarHorariosLivres(UUID profissionalId, LocalDate data, UUID servicoId) {
        log.info("Buscando horários livres para profissional {} na data {}", profissionalId, data);

        Profissional profissional = profissionalRepository.findById(profissionalId)
                .orElseThrow(() -> new ResourceNotFoundException("Profissional não encontrado com o ID: " + profissionalId));

        Servico servico = servicoRepository.findById(servicoId)
                .orElseThrow(() -> new ResourceNotFoundException("Serviço não encontrado com o ID: " + servicoId));

        if (!profissional.getServicos().contains(servico)) {
            throw new BusinessException("Profissional não realiza este serviço");
        }

        if (profissional.getStatus() != Status.ATIVO) {
            throw new BusinessException("Profissional não está ativo");
        }

        if (servico.getStatus() != Status.ATIVO) {
            throw new BusinessException("Serviço não está ativo");
        }

        LocalDateTime inicioDia = data.atStartOfDay();
        LocalDateTime fimDia = data.atTime(23, 59, 59);

        List<Agendamento> agendamentosDoDia = repository
                .findByProfissionalIdAndDataHoraInicioBetweenOrderByDataHoraInicioAsc(
                        profissionalId, inicioDia, fimDia, StatusAgendamento.CANCELADO);

        int duracaoMinutos = servico.getDuracaoMinutos().intValue();

        // Horário de funcionamento: 8h às 19h
        LocalDateTime abertura = data.atTime(8, 0);
        LocalDateTime fechamento = data.atTime(19, 0);

        LocalDateTime limiteHoje = data.equals(LocalDate.now())
                ? LocalDateTime.now().plusHours(1)
                : null;

        List<HorarioLivreDTO> horariosLivres = new ArrayList<>();
        LocalDateTime slotCursor = abertura;

        while (slotCursor.plusMinutes(duracaoMinutos).isBefore(fechamento)
                || slotCursor.plusMinutes(duracaoMinutos).isEqual(fechamento)) {
            LocalDateTime slotFim = slotCursor.plusMinutes(duracaoMinutos);

            Agendamento conflito = null;
            for (Agendamento agendamento : agendamentosDoDia) {
                if (slotFim.isAfter(agendamento.getDataHoraInicio())
                        && slotCursor.isBefore(agendamento.getDataHoraFim())) {
                    conflito = agendamento;
                    break;
                }
            }

            boolean livre = conflito == null;

            if (livre && limiteHoje != null && slotCursor.isBefore(limiteHoje)) {
                slotCursor = slotFim;
                continue;
            }

            horariosLivres.add(new HorarioLivreDTO(
                    slotCursor,
                    slotFim,
                    livre,
                    conflito != null ? conflito.getId() : null,
                    conflito != null ? conflito.getCliente().getNome() : null,
                    conflito != null ? conflito.getServico().getNome() : null,
                    conflito != null ? conflito.getProfissional().getNome() : null));

            slotCursor = slotFim;
        }

        return horariosLivres;
    }

    private void atualizarUltimoAgendamentoClienteInterno(UUID clienteId, LocalDateTime dataHora) {
        clienteRepository.findById(clienteId).ifPresent(cliente -> {
            cliente.setUltimoAgendamento(dataHora);
            clienteRepository.save(cliente);
            log.debug("Ultimo agendamento do cliente {} atualizado para {}", clienteId, dataHora);
        });
    }
}