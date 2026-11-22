package pt.unl.fct.msp.elderlyhealth.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Parametros;

@Service
public class ParametrosService {
    private final Parametros atuais = new Parametros();

    public synchronized Parametros obter() {
        return atuais.copia();
    }

    public synchronized Parametros atualizar(Parametros novos) {
        List<String> erros = validar(novos);
        if (!erros.isEmpty()) {
            throw new PedidoInvalidoException(String.join("; ", erros));
        }
        atuais.copiarDe(novos);
        return obter();
    }

    static List<String> validar(Parametros p) {
        List<String> erros = new ArrayList<>();
        if (!(p.getTensaoSistolicaGraveBaixa() < p.getTensaoSistolicaBaixa()
                && p.getTensaoSistolicaBaixa() < p.getTensaoSistolicaAlta()
                && p.getTensaoSistolicaAlta() < p.getTensaoSistolicaGrave())) {
            erros.add("Os limites da sistólica têm de crescer: grave baixa < baixa < alta < grave");
        }
        if (!(p.getTensaoDiastolicaBaixa() < p.getTensaoDiastolicaAlta()
                && p.getTensaoDiastolicaAlta() < p.getTensaoDiastolicaGrave())) {
            erros.add("Os limites da diastólica têm de crescer: baixa < alta < grave");
        }
        entre(erros, "Tempo de resposta à queda (segundos)", p.getRespostaQuedaSegundos(), 15, 600);
        entre(erros, "Tempo de confirmação do contacto (segundos)", p.getConfirmacaoContactoSegundos(), 15, 600);
        entre(erros, "Tempo limite do registo (minutos)", p.getRegistoMinutos(), 5, 120);
        entre(erros, "Tempo até desligar o fogão (minutos)", p.getFogaoMinutos(), 5, 180);
        entre(erros, "Intervalo de monitorização (minutos)", p.getMonitorizacaoIntervaloMinutos(), 5, 240);
        entre(erros, "Duração máxima da visita (minutos)", p.getVisitaDuracaoMaximaMinutos(), 15, 480);
        entre(erros, "Antecedência mínima da visita (horas)", p.getVisitaAntecedenciaMinimaHoras(), 0, 72);
        entre(erros, "Antecedência máxima da visita (dias)", p.getVisitaMaxDiasAntecedencia(), 1, 180);
        entre(erros, "Duração máxima do turno (horas)", p.getTurnoDuracaoMaximaHoras(), 4, 24);
        if (!horas(p.getMonitorizacaoHoraInicio(), p.getMonitorizacaoHoraFim())) {
            erros.add("O horário de monitorização é inválido");
        }
        if (!horas(p.getVisitaHoraInicio(), p.getVisitaHoraFim())) {
            erros.add("O horário de visitas é inválido");
        }
        return erros;
    }

    private static boolean horas(int inicio, int fim) {
        return inicio >= 0 && fim <= 24 && inicio < fim;
    }

    private static void entre(List<String> erros, String nome, int valor, int min, int max) {
        if (valor < min || valor > max) {
            erros.add(nome + " tem de estar entre " + min + " e " + max);
        }
    }
}
