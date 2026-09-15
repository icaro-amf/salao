package br.com.spacovip.salao.controller;

import br.com.spacovip.salao.dto.agendamento.AgendamentoRequestDTO;
import br.com.spacovip.salao.dto.agendamento.AgendamentoResponseDTO;
import br.com.spacovip.salao.dto.agendamento.AgendamentoStatusDTO;
import br.com.spacovip.salao.dto.agendamento.HorarioLivreDTO;
import br.com.spacovip.salao.enums.StatusAgendamento;
import br.com.spacovip.salao.service.AgendamentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/spacovip/agendamentos")
@RequiredArgsConstructor
@Validated
@Tag(name = "Agendamentos", description = "Endpoints para gerenciamento de agendamentos do salão")
public class AgendamentoController {

    private final AgendamentoService service;

    @PostMapping
    @Operation(summary = "Cadastrar novo agendamento", description = "Cria um novo agendamento. Valida: cliente/profissional/serviço ativos, profissional livre no horário, antecedência mínima de 1 hora.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Agendamento criado com sucesso",
                    content = @Content(schema = @Schema(implementation = AgendamentoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou antecedência insuficiente"),
            @ApiResponse(responseCode = "404", description = "Cliente, profissional ou serviço não encontrado"),
            @ApiResponse(responseCode = "409", description = "Conflito de horário do profissional"),
            @ApiResponse(responseCode = "415", description = "Content-Type não suportado")
    })
    public ResponseEntity<AgendamentoResponseDTO> cadastrar(
            @Parameter(description = "Dados do agendamento", required = true)
            @Valid @RequestBody AgendamentoRequestDTO request) {
        AgendamentoResponseDTO response = service.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Listar agendamentos com paginação e filtros", description = "Retorna uma página de agendamentos. Filtros opcionais: clienteId, profissionalId, status, dataInicio, dataFim.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de agendamentos retornada com sucesso"),
            @ApiResponse(responseCode = "400", description = "Parâmetros inválidos")
    })
    public ResponseEntity<Page<AgendamentoResponseDTO>> listar(
            @Parameter(description = "ID do cliente para filtrar") @RequestParam(required = false) UUID clienteId,
            @Parameter(description = "ID do profissional para filtrar") @RequestParam(required = false) UUID profissionalId,
            @Parameter(description = "Status para filtrar") @RequestParam(required = false) StatusAgendamento status,
            @Parameter(description = "Data inicial (ISO 8601)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @Parameter(description = "Data final (ISO 8601)") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
            @Parameter(description = "Parâmetros de paginação") @PageableDefault(size = 10, sort = {"dataHoraInicio", "id"}) Pageable paginacao) {
        Page<AgendamentoResponseDTO> response = service.buscarTodos(paginacao, clienteId, profissionalId, status, dataInicio, dataFim);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar agendamento por ID", description = "Retorna os detalhes de um agendamento específico.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Agendamento encontrado",
                    content = @Content(schema = @Schema(implementation = AgendamentoResponseDTO.class))),
            @ApiResponse(responseCode = "404", description = "Agendamento não encontrado"),
            @ApiResponse(responseCode = "400", description = "UUID malformado")
    })
    public ResponseEntity<AgendamentoResponseDTO> buscarPorId(
            @Parameter(description = "ID do agendamento (UUID)", required = true, example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
            @PathVariable @NotNull UUID id) {
        AgendamentoResponseDTO response = service.buscarPorId(id);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Alterar status do agendamento", description = "Altera o status do agendamento. Transições válidas: AGENDADO→CONFIRMADO/CANCELADO, CONFIRMADO→EM_ANDAMENTO/CANCELADO, EM_ANDAMENTO→CONCLUIDO/CANCELADO/NAO_COMPARECEU.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Status alterado com sucesso",
                    content = @Content(schema = @Schema(implementation = AgendamentoResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "Transição de status inválida"),
            @ApiResponse(responseCode = "404", description = "Agendamento não encontrado"),
            @ApiResponse(responseCode = "415", description = "Content-Type não suportado")
    })
    public ResponseEntity<AgendamentoResponseDTO> atualizarStatus(
            @Parameter(description = "ID do agendamento", required = true, example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
            @PathVariable @NotNull UUID id,
            @Parameter(description = "Novo status", required = true)
            @Valid @RequestBody AgendamentoStatusDTO request) {
        AgendamentoResponseDTO response = service.atualizarStatus(id, request);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancelar agendamento", description = "Cancela um agendamento (status = CANCELADO). Não remove do banco.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Agendamento cancelado com sucesso"),
            @ApiResponse(responseCode = "404", description = "Agendamento não encontrado"),
            @ApiResponse(responseCode = "400", description = "Agendamento já cancelado, concluído ou não compareceu"),
            @ApiResponse(responseCode = "415", description = "Content-Type não suportado")
    })
    public ResponseEntity<Void> cancelar(
            @Parameter(description = "ID do agendamento a cancelar", required = true, example = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
            @PathVariable @NotNull UUID id) {
        service.cancelar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/horarios-livres")
    @Operation(summary = "Buscar horários livres", description = "Retorna lista de horários livres para um profissional em uma data específica, baseados na duração do serviço.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Lista de horários livres",
                    content = @Content(schema = @Schema(implementation = HorarioLivreDTO.class))),
            @ApiResponse(responseCode = "400", description = "Parâmetros inválidos"),
            @ApiResponse(responseCode = "404", description = "Profissional ou serviço não encontrado")
    })
    public ResponseEntity<List<HorarioLivreDTO>> buscarHorariosLivres(
            @Parameter(description = "ID do profissional", required = true) @RequestParam UUID profissionalId,
            @Parameter(description = "Data (ISO 8601)", required = true) @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @Parameter(description = "ID do serviço", required = true) @RequestParam UUID servicoId) {
        List<HorarioLivreDTO> response = service.buscarHorariosLivres(profissionalId, data, servicoId);
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}