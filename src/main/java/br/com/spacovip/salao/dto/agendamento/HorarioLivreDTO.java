package br.com.spacovip.salao.dto.agendamento;

import java.time.LocalDateTime;
import java.util.UUID;

public record HorarioLivreDTO(
        LocalDateTime inicio,
        LocalDateTime fim,
        boolean livre,
        UUID agendamentoId,
        String clienteNome,
        String servicoNome,
        String profissionalNome
) {
}