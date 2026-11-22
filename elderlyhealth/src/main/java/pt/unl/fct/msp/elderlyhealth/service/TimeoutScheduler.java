package pt.unl.fct.msp.elderlyhealth.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TimeoutScheduler {
    private final RegistoContaService registos;
    private final ContactoFamiliarService contactos;
    private final DetecaoQuedaService quedas;
    private final FogaoService fogao;
    private final MonitorizacaoService monitorizacao;

    public TimeoutScheduler(RegistoContaService registos, ContactoFamiliarService contactos,
                            DetecaoQuedaService quedas, FogaoService fogao, MonitorizacaoService monitorizacao) {
        this.registos = registos;
        this.contactos = contactos;
        this.quedas = quedas;
        this.fogao = fogao;
        this.monitorizacao = monitorizacao;
    }

    @Scheduled(fixedDelayString = "${elderlyhealth.scheduler.intervalo-ms:5000}")
    public void verificarTimers() {
        registos.expirarPendentes();
        contactos.expirarPendentes();
        quedas.escalarSemResposta();
        fogao.verificarTempo();
        monitorizacao.executar();
    }
}
