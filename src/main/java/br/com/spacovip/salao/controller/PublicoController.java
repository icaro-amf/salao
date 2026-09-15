package br.com.spacovip.salao.controller;

import br.com.spacovip.salao.dto.publico.ProfissionalPublicoDTO;
import br.com.spacovip.salao.dto.publico.ServicoPublicoDTO;
import br.com.spacovip.salao.service.ProfissionalService;
import br.com.spacovip.salao.service.ServicoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/spacovip/publico")
@RequiredArgsConstructor
@Tag(name = "Público", description = "Endpoints públicos do site institucional (somente leitura, apenas registros ativos)")
public class PublicoController {

    private final ServicoService servicoService;
    private final ProfissionalService profissionalService;

    @GetMapping("/servicos")
    @Operation(summary = "Listar serviços públicos", description = "Retorna os serviços ativos para exibição no site, com preços e duração.")
    public List<ServicoPublicoDTO> listarServicos() {
        return servicoService.listarPublicos();
    }

    @GetMapping("/profissionais")
    @Operation(summary = "Listar profissionais públicos", description = "Retorna os profissionais ativos para exibição no site, com suas especialidades.")
    public List<ProfissionalPublicoDTO> listarProfissionais() {
        return profissionalService.listarPublicos();
    }
}