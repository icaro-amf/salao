package br.com.spacovip.salao.dto.publico;

import br.com.spacovip.salao.domain.servico.Servico;

import java.math.BigDecimal;
import java.util.UUID;

public record ServicoPublicoDTO(
        UUID id,
        String nome,
        String descricao,
        Long duracaoMinutos,
        BigDecimal preco
) {
    public ServicoPublicoDTO(Servico servico) {
        this(
                servico.getId(),
                servico.getNome(),
                servico.getDescricao(),
                servico.getDuracaoMinutos(),
                servico.getPreco()
        );
    }
}