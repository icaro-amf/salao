package br.com.salao.dto.agendamento;

import br.com.salao.enums.StatusAgendamento;
import jakarta.validation.constraints.NotNull;

public record AgendamentoStatusDTO(
        @NotNull(message = "Status é obrigatório")
        StatusAgendamento status
) {
}