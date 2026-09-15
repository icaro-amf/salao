package br.com.spacovip.salao.scheduler;

import br.com.spacovip.salao.service.ClienteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AgendadorInativacaoCliente {

    private final ClienteService clienteService;

    @Scheduled(cron = "0 0 2 * * *")
    public void executarRotinaInativacao() {
        log.info("Iniciando rotina agendada de inativação automática de clientes");
        clienteService.processarInativacaoAutomatica();
        clienteService.excluirClientesInativosAntigos();
        log.info("Rotina agendada de inativação concluída");
    }
}