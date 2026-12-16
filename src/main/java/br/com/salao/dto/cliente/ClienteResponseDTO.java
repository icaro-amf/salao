package br.com.salao.dto.cliente;

import br.com.salao.enums.Sexo;
import br.com.salao.enums.Status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record ClienteResponseDTO(
        UUID id,
        String nome,
        String email,
        String telefone,
        LocalDate dataNascimento,
        Status status,
        Sexo sexo,
        LocalDateTime dataCadastro,
        LocalDateTime dataAtualizacao
) {
}
