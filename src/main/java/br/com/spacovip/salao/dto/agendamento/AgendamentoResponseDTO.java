package br.com.spacovip.salao.dto.agendamento;

import br.com.spacovip.salao.domain.agendamento.Agendamento;
import br.com.spacovip.salao.domain.cliente.Cliente;
import br.com.spacovip.salao.domain.profissional.Profissional;
import br.com.spacovip.salao.domain.servico.Servico;
import br.com.spacovip.salao.enums.StatusAgendamento;

import java.time.LocalDateTime;
import java.util.UUID;

public record AgendamentoResponseDTO(
        UUID id,
        UUID clienteId,
        String clienteNome,
        UUID profissionalId,
        String profissionalNome,
        UUID servicoId,
        String servicoNome,
        Long servicoDuracaoMinutos,
        LocalDateTime dataHoraInicio,
        LocalDateTime dataHoraFim,
        StatusAgendamento status,
        String observacoes,
        LocalDateTime dataCadastro,
        LocalDateTime dataAtualizacao
) {
    public AgendamentoResponseDTO(Agendamento agendamento) {
        this(
                agendamento.getId(),
                agendamento.getCliente().getId(),
                agendamento.getCliente().getNome(),
                agendamento.getProfissional().getId(),
                agendamento.getProfissional().getNome(),
                agendamento.getServico().getId(),
                agendamento.getServico().getNome(),
                agendamento.getServico().getDuracaoMinutos(),
                agendamento.getDataHoraInicio(),
                agendamento.getDataHoraFim(),
                agendamento.getStatus(),
                agendamento.getObservacoes(),
                agendamento.getDataCadastro(),
                agendamento.getDataAtualizacao()
        );
    }
}