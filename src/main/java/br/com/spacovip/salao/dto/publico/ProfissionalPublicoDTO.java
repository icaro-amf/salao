package br.com.spacovip.salao.dto.publico;

import br.com.spacovip.salao.domain.profissional.Profissional;
import br.com.spacovip.salao.domain.servico.Servico;
import br.com.spacovip.salao.enums.Sexo;
import br.com.spacovip.salao.enums.Status;

import java.util.List;
import java.util.UUID;

public record ProfissionalPublicoDTO(
        UUID id,
        String nome,
        String descricao,
        Sexo sexo,
        List<String> servicos
) {
    public ProfissionalPublicoDTO(Profissional profissional) {
        this(
                profissional.getId(),
                profissional.getNome(),
                profissional.getDescricao(),
                profissional.getSexo(),
                profissional.getServicos() != null
                        ? profissional.getServicos().stream()
                        .filter(s -> s.getStatus() == Status.ATIVO)
                        .map(Servico::getNome)
                        .sorted()
                        .toList()
                        : List.of()
        );
    }
}