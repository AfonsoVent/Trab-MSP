package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Random;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.dto.EstadoMonitorizacao;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.Parametros;

@Service
public class MonitorizacaoService {
    private final IdosoService idosos;
    private final TensaoArterialService tensao;
    private final ParametrosService parametros;
    private final Clock clock;
    private final Random random = new Random();
    private Instant ultimaRonda;

    public MonitorizacaoService(IdosoService idosos, TensaoArterialService tensao, ParametrosService parametros, Clock clock) {
        this.idosos = idosos;
        this.tensao = tensao;
        this.parametros = parametros;
        this.clock = clock;
    }

    public boolean dentroDoHorario() {
        Parametros p = parametros.obter();
        int hora = Tempo.agora(clock).getHour();
        return hora >= p.getMonitorizacaoHoraInicio() && hora < p.getMonitorizacaoHoraFim();
    }

    public synchronized int executar() {
        Parametros p = parametros.obter();
        if (!p.isSimularDispositivos() || !dentroDoHorario()) {
            return 0;
        }
        Instant agora = clock.instant();
        if (ultimaRonda != null && agora.isBefore(ultimaRonda.plus(Duration.ofMinutes(p.getMonitorizacaoIntervaloMinutos())))) {
            return 0;
        }
        ultimaRonda = agora;
        int n = 0;
        for (Idoso i : idosos.listar()) {
            if (i.isAtivo()) {
                int sis = 112 + random.nextInt(26);
                int dia = 68 + random.nextInt(16);
                tensao.registarMedicao(i.getId(), "tensiometro-simulado", sis, dia, 60 + random.nextInt(30));
                n++;
            }
        }
        return n;
    }

    public synchronized EstadoMonitorizacao estado() {
        Parametros p = parametros.obter();
        LocalDateTime proxima = null;
        if (p.isSimularDispositivos()) {
            proxima = ultimaRonda == null ? Tempo.agora(clock)
                    : LocalDateTime.ofInstant(ultimaRonda, Tempo.ZONA).plusMinutes(p.getMonitorizacaoIntervaloMinutos());
        }
        return new EstadoMonitorizacao(dentroDoHorario(), p.isSimularDispositivos(), p.getMonitorizacaoHoraInicio(),
                p.getMonitorizacaoHoraFim(), p.getMonitorizacaoIntervaloMinutos(),
                ultimaRonda == null ? null : LocalDateTime.ofInstant(ultimaRonda, Tempo.ZONA), proxima);
    }
}
