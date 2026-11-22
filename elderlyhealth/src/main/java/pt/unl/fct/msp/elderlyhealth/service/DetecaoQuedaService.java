package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.AlertaQueda;
import pt.unl.fct.msp.elderlyhealth.model.CategoriaDocumento;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoQueda;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.repository.AlertaQuedaRepository;

@Service
public class DetecaoQuedaService {
    private final AlertaQuedaRepository alertas;
    private final IdosoService idosos;
    private final NotificacaoService notificacoes;
    private final DocumentoService documentos;
    private final ParametrosService parametros;
    private final Clock clock;

    public DetecaoQuedaService(AlertaQuedaRepository alertas, IdosoService idosos,
                               NotificacaoService notificacoes, DocumentoService documentos,
                               ParametrosService parametros, Clock clock) {
        this.alertas = alertas;
        this.idosos = idosos;
        this.notificacoes = notificacoes;
        this.documentos = documentos;
        this.parametros = parametros;
        this.clock = clock;
    }

    private Duration timeoutResposta() {
        return Duration.ofSeconds(parametros.obter().getRespostaQuedaSegundos());
    }

    public synchronized AlertaQueda registarQueda(Long idosoId, String sensorId) {
        Idoso idoso = idosos.obterAtivo(idosoId);
        AlertaQueda a = new AlertaQueda();
        a.setIdosoId(idosoId);
        a.setSensorId(sensorId);
        a.setQuarto(idoso.getQuarto());
        a.setEstado(EstadoQueda.AGUARDA_RESPOSTA_IDOSO);
        a.setDetetadoEm(clock.instant());
        alertas.guardar(a);
        notificacoes.enviar(Destinatario.IDOSO, idosoId, ref(a),
                "Detetámos uma possível queda. Precisa de ajuda? Sem resposta em "
                        + timeoutResposta().toSeconds() + " segundos, a enfermagem será alertada.");
        return a;
    }

    public synchronized AlertaQueda responder(Long alertaId, boolean precisaAjuda) {
        AlertaQueda a = procurar(alertaId);
        escalarSeExpirou(a);
        if (a.getEstado() != EstadoQueda.AGUARDA_RESPOSTA_IDOSO) {
            throw new EstadoInvalidoException("Este alerta já não está à espera de resposta (" + a.getEstado() + ")");
        }
        if (!precisaAjuda) {
            a.setEstado(EstadoQueda.DESCARTADO);
            a.setRegistadoEm(clock.instant());
            alertas.guardar(a);
            notificacoes.enviar(Destinatario.IDOSO, a.getIdosoId(), ref(a), "Incidente descartado. Ainda bem que está bem!");
            return a;
        }
        return alertarEnfermeiro(a, false);
    }

    public synchronized AlertaQueda atender(Long alertaId, String enfermeiro, String relatorio) {
        AlertaQueda a = procurar(alertaId);
        escalarSeExpirou(a);
        if (a.getEstado() != EstadoQueda.INCIDENTE_REGISTADO) {
            throw new EstadoInvalidoException("Só é possível registar o atendimento de um incidente registado (estado atual: "
                    + a.getEstado() + ")");
        }
        a.setEnfermeiro(enfermeiro);
        a.setRelatorio(relatorio);
        a.setEstado(EstadoQueda.ATENDIDO);
        a.setAtendidoEm(clock.instant());
        alertas.guardar(a);
        documentos.substituirTexto(a.getIdosoId(), CategoriaDocumento.RELATORIOS, a.getDocumento(), texto(a));
        return a;
    }

    public synchronized AlertaQueda obter(Long alertaId) {
        AlertaQueda a = procurar(alertaId);
        escalarSeExpirou(a);
        return a;
    }

    public synchronized List<AlertaQueda> listar(EstadoQueda estado) {
        alertas.todos().forEach(this::escalarSeExpirou);
        return alertas.filtrar(a -> estado == null || a.getEstado() == estado);
    }

    public synchronized long ativas(Long idosoId) {
        return listar(null).stream()
                .filter(a -> a.getIdosoId().equals(idosoId))
                .filter(a -> a.getEstado() == EstadoQueda.AGUARDA_RESPOSTA_IDOSO
                        || a.getEstado() == EstadoQueda.INCIDENTE_REGISTADO)
                .count();
    }

    public synchronized void escalarSemResposta() {
        alertas.todos().forEach(this::escalarSeExpirou);
    }

    private void escalarSeExpirou(AlertaQueda a) {
        if (a.getEstado() == EstadoQueda.AGUARDA_RESPOSTA_IDOSO
                && clock.instant().isAfter(a.getDetetadoEm().plus(timeoutResposta()))) {
            alertarEnfermeiro(a, true);
        }
    }

    private AlertaQueda alertarEnfermeiro(AlertaQueda a, boolean porTimeout) {
        Idoso idoso = idosos.obter(a.getIdosoId());
        a.setQuarto(idoso.getQuarto());
        a.setEscaladoPorTimeout(porTimeout);
        notificacoes.enviar(Destinatario.ENFERMEIRO, a.getIdosoId(), ref(a),
                "QUEDA: " + idoso.getNome() + " — quarto " + (idoso.getQuarto() == null ? "desconhecido" : idoso.getQuarto())
                        + (porTimeout ? " (sem resposta do idoso)" : " (idoso pediu ajuda)")
                        + ". Info médica: " + idoso.getInformacaoMedica());
        a.setEstado(EstadoQueda.INCIDENTE_REGISTADO);
        a.setRegistadoEm(clock.instant());
        alertas.guardar(a);
        a.setDocumento("incidente-queda-" + a.getId() + ".txt");
        a.setDocumento(documentos.guardarTexto(a.getIdosoId(), CategoriaDocumento.RELATORIOS, a.getDocumento(), texto(a)).nome());
        alertas.guardar(a);
        notificacoes.enviar(Destinatario.FAMILIA, a.getIdosoId(), ref(a),
                "Foi registado um incidente de queda de " + idoso.getNome() + ". A equipa de enfermagem já foi alertada.");
        return a;
    }

    private String texto(AlertaQueda a) {
        Idoso idoso = idosos.obter(a.getIdosoId());
        return "RELATÓRIO DE INCIDENTE — QUEDA #" + a.getId() + "\n\n"
                + "Idoso: " + idoso.getNome() + " (NIF " + idoso.getNif() + ")\n"
                + "Quarto: " + a.getQuarto() + "\n"
                + "Sensor: " + (a.getSensorId() == null ? "-" : a.getSensorId()) + "\n"
                + "Queda detetada: " + Tempo.DATA_HORA.format(a.getDetetadoEm()) + "\n"
                + "Enfermeiro alertado: " + Tempo.DATA_HORA.format(a.getRegistadoEm())
                + (a.isEscaladoPorTimeout() ? " (sem resposta do idoso)" : " (idoso pediu ajuda)") + "\n"
                + "Estado: " + a.getEstado() + "\n"
                + (a.getAtendidoEm() == null ? ""
                : "\nAtendido por: " + a.getEnfermeiro() + " em " + Tempo.DATA_HORA.format(a.getAtendidoEm()) + "\n"
                + "Relatório do atendimento:\n" + a.getRelatorio() + "\n");
    }

    private AlertaQueda procurar(Long id) {
        return alertas.procurar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Alerta de queda " + id + " não existe"));
    }

    private static String ref(AlertaQueda a) {
        return "QUEDA#" + a.getId();
    }
}
