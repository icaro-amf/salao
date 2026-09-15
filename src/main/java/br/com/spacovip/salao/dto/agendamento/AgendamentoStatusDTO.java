package br.com.spacovip.salao.dto.agendamento;

import br.com.spacovip.salao.enums.StatusAgendamento;
import jakarta.validation.constraints.NotNull;

public record AgendamentoStatusDTO(
        @NotNull(message = "Status é obrigatório")
        StatusAgendamento status
) {
}