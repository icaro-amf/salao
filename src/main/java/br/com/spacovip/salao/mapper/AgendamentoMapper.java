package br.com.spacovip.salao.mapper;

import br.com.spacovip.salao.domain.agendamento.Agendamento;
import br.com.spacovip.salao.domain.cliente.Cliente;
import br.com.spacovip.salao.domain.profissional.Profissional;
import br.com.spacovip.salao.domain.servico.Servico;
import br.com.spacovip.salao.dto.agendamento.AgendamentoRequestDTO;
import br.com.spacovip.salao.dto.agendamento.AgendamentoResponseDTO;
import br.com.spacovip.salao.repository.ClienteRepository;
import br.com.spacovip.salao.repository.ProfissionalRepository;
import br.com.spacovip.salao.repository.ServicoRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class AgendamentoMapper {

    private final ClienteRepository clienteRepository;
    private final ProfissionalRepository profissionalRepository;
    private final ServicoRepository servicoRepository;

    public AgendamentoMapper(ClienteRepository clienteRepository,
                             ProfissionalRepository profissionalRepository,
                             ServicoRepository servicoRepository) {
        this.clienteRepository = clienteRepository;
        this.profissionalRepository = profissionalRepository;
        this.servicoRepository = servicoRepository;
    }

    public Agendamento toEntity(AgendamentoRequestDTO request) {
        if (request == null) return null;

        Agendamento agendamento = new Agendamento();

        Cliente cliente = clienteRepository.getReferenceById(request.clienteId());
        Profissional profissional = profissionalRepository.getReferenceById(request.profissionalId());
        Servico servico = servicoRepository.getReferenceById(request.servicoId());

        agendamento.setCliente(cliente);
        agendamento.setProfissional(profissional);
        agendamento.setServico(servico);
        agendamento.setDataHoraInicio(request.dataHoraInicio());
        agendamento.setDataHoraFim(request.dataHoraInicio().plusMinutes(servico.getDuracaoMinutos()));
        agendamento.setObservacoes(request.observacoes());

        return agendamento;
    }

    public AgendamentoResponseDTO toResponse(Agendamento entity) {
        if (entity == null) return null;
        return new AgendamentoResponseDTO(entity);
    }
}