package br.com.spacovip.salao.repository;

import br.com.spacovip.salao.domain.agendamento.Agendamento;
import br.com.spacovip.salao.enums.StatusAgendamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AgendamentoRepository extends JpaRepository<Agendamento, UUID> {

    boolean existsByProfissionalIdAndDataHoraInicioLessThanAndDataHoraFimGreaterThanAndStatusNot(
            UUID profissionalId,
            LocalDateTime fim,
            LocalDateTime inicio,
            StatusAgendamento cancelado
    );

    Page<Agendamento> findByClienteId(UUID clienteId, Pageable pageable);

    Page<Agendamento> findByProfissionalId(UUID profissionalId, Pageable pageable);

    Page<Agendamento> findByStatus(StatusAgendamento status, Pageable pageable);

    Page<Agendamento> findByDataHoraInicioBetween(LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    Page<Agendamento> findByClienteIdAndProfissionalId(UUID clienteId, UUID profissionalId, Pageable pageable);

    Page<Agendamento> findByClienteIdAndStatus(UUID clienteId, StatusAgendamento status, Pageable pageable);

    Page<Agendamento> findByProfissionalIdAndStatus(UUID profissionalId, StatusAgendamento status, Pageable pageable);

    Page<Agendamento> findByClienteIdAndProfissionalIdAndStatus(
            UUID clienteId, UUID profissionalId, StatusAgendamento status, Pageable pageable);

    Page<Agendamento> findByClienteIdAndProfissionalIdAndStatusAndDataHoraInicioBetween(
            UUID clienteId, UUID profissionalId, StatusAgendamento status,
            LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    Page<Agendamento> findByClienteIdAndProfissionalIdAndDataHoraInicioBetween(
            UUID clienteId, UUID profissionalId,
            LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    Page<Agendamento> findByClienteIdAndStatusAndDataHoraInicioBetween(
            UUID clienteId, StatusAgendamento status,
            LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    Page<Agendamento> findByProfissionalIdAndStatusAndDataHoraInicioBetween(
            UUID profissionalId, StatusAgendamento status,
            LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    Page<Agendamento> findByClienteIdAndDataHoraInicioBetween(
            UUID clienteId, LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    Page<Agendamento> findByProfissionalIdAndDataHoraInicioBetween(
            UUID profissionalId, LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    Page<Agendamento> findByStatusAndDataHoraInicioBetween(
            StatusAgendamento status, LocalDateTime inicio, LocalDateTime fim, Pageable pageable);

    @Query("SELECT a FROM Agendamento a WHERE a.profissional.id = :profissionalId " +
           "AND a.dataHoraInicio >= :inicioDia AND a.dataHoraInicio < :fimDia " +
           "AND a.status != :cancelado " +
           "ORDER BY a.dataHoraInicio ASC")
    List<Agendamento> findByProfissionalIdAndDataHoraInicioBetweenOrderByDataHoraInicioAsc(
            @Param("profissionalId") UUID profissionalId,
            @Param("inicioDia") LocalDateTime inicioDia,
            @Param("fimDia") LocalDateTime fimDia,
            @Param("cancelado") StatusAgendamento cancelado
    );
}