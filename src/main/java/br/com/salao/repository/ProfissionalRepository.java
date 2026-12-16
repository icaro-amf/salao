package br.com.salao.repository;

import br.com.salao.domain.profissional.Profissional;
import br.com.salao.enums.Status;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProfissionalRepository extends JpaRepository<Profissional, UUID> {

    boolean existsByEmail(String email);
    boolean existsByTelefone(String telefone);
    List<Profissional> findByStatusOrderByNomeAsc(Status status);
}
