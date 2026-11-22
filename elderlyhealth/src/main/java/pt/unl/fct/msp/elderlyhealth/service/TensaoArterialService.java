package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.CategoriaDocumento;
import pt.unl.fct.msp.elderlyhealth.model.ClassificacaoTensao;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoApoioTensao;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.MedicaoTensao;
import pt.unl.fct.msp.elderlyhealth.model.Parametros;
import pt.unl.fct.msp.elderlyhealth.repository.MedicaoTensaoRepository;

@Service
public class TensaoArterialService {
    private final MedicaoTensaoRepository medicoes;
    private final IdosoService idosos;
    private final NotificacaoService notificacoes;
    private final DocumentoService documentos;
    private final ParametrosService parametros;
    private final Clock clock;

    public TensaoArterialService(MedicaoTensaoRepository medicoes, IdosoService idosos,
                                 NotificacaoService notificacoes, DocumentoService documentos,
                                 ParametrosService parametros, Clock clock) {
        this.medicoes = medicoes;
        this.idosos = idosos;
        this.notificacoes = notificacoes;
        this.documentos = documentos;
        this.parametros = parametros;
        this.clock = clock;
    }

    public static ClassificacaoTensao classificar(Parametros p, int sistolica, int diastolica) {
        if (sistolica >= p.getTensaoSistolicaGrave() || diastolica >= p.getTensaoDiastolicaGrave()
                || sistolica < p.getTensaoSistolicaGraveBaixa()) {
            return ClassificacaoTensao.ALERTA_GRAVE;
        }
        if (sistolica >= p.getTensaoSistolicaAlta() || diastolica >= p.getTensaoDiastolicaAlta()
                || sistolica < p.getTensaoSistolicaBaixa() || diastolica < p.getTensaoDiastolicaBaixa()) {
            return ClassificacaoTensao.ALERTA_NAO_GRAVE;
        }
        return ClassificacaoTensao.NORMAL;
    }

    public ClassificacaoTensao classificar(int sistolica, int diastolica) {
        return classificar(parametros.obter(), sistolica, diastolica);
    }

    public synchronized MedicaoTensao registarMedicao(Long idosoId, String dispositivoId,
                                                      int sistolica, int diastolica, Integer pulso) {
        Idoso idoso = idosos.obterAtivo(idosoId);
        if (sistolica <= diastolica) {
            throw new PedidoInvalidoException("A tensão sistólica tem de ser maior do que a diastólica");
        }
        Parametros p = parametros.obter();
        MedicaoTensao m = new MedicaoTensao();
        m.setIdosoId(idosoId);
        m.setDispositivoId(dispositivoId);
        m.setSistolica(sistolica);
        m.setDiastolica(diastolica);
        m.setPulso(pulso);
        m.setMedidoEm(clock.instant());
        m.setClassificacao(classificar(p, sistolica, diastolica));
        m.setRecomendacoes(List.of());
        medicoes.guardar(m);

        String ref = ref(m);
        String valores = sistolica + "/" + diastolica + " mmHg";
        switch (m.getClassificacao()) {
            case NORMAL -> notificacoes.enviar(Destinatario.IDOSO, idosoId, ref,
                    "Tensão arterial saudável (" + valores + ")");
            case ALERTA_NAO_GRAVE -> {
                m.setRecomendacoes(gerarRelatorioCuidados(p, sistolica, diastolica));
                notificacoes.enviar(Destinatario.IDOSO, idosoId, ref,
                        "Tensão fora do normal (" + valores + "). Recomendações: " + String.join("; ", m.getRecomendacoes()));
            }
            case ALERTA_GRAVE -> {
                m.setEstadoApoio(EstadoApoioTensao.AGUARDA_APOIO);
                notificacoes.enviar(Destinatario.ENFERMEIRO, idosoId, ref,
                        "URGENTE: tensão arterial de " + idoso.getNome() + " em " + valores
                                + " — quarto " + idoso.getQuarto() + ". Preste apoio e registe-o na aplicação.");
                notificacoes.enviar(Destinatario.IDOSO, idosoId, ref,
                        "A sua tensão está em " + valores + ". A equipa de enfermagem foi alertada e vai ter consigo.");
            }
        }
        medicoes.guardar(m);
        return m;
    }

    public synchronized MedicaoTensao prestarApoio(Long medicaoId, String enfermeiro, String notas) {
        MedicaoTensao m = medicoes.procurar(medicaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Medição " + medicaoId + " não existe"));
        if (m.getEstadoApoio() != EstadoApoioTensao.AGUARDA_APOIO) {
            throw new EstadoInvalidoException("Esta medição não está à espera de apoio");
        }
        Idoso idoso = idosos.obter(m.getIdosoId());
        m.setEstadoApoio(EstadoApoioTensao.APOIO_PRESTADO);
        m.setApoioPor(enfermeiro);
        m.setApoioNotas(notas);
        m.setApoioEm(clock.instant());
        m.setRecomendacoes(gerarRelatorioCuidados(parametros.obter(), m.getSistolica(), m.getDiastolica()));
        medicoes.guardar(m);
        String texto = "RELATÓRIO DE CUIDADOS — TENSÃO ARTERIAL #" + m.getId() + "\n\n"
                + "Idoso: " + idoso.getNome() + " (NIF " + idoso.getNif() + ")\n"
                + "Quarto: " + idoso.getQuarto() + "\n"
                + "Medição: " + m.getSistolica() + "/" + m.getDiastolica() + " mmHg"
                + (m.getPulso() == null ? "" : ", pulso " + m.getPulso() + " bpm") + "\n"
                + "Medido em: " + Tempo.DATA_HORA.format(m.getMedidoEm()) + "\n"
                + "Classificação: alerta grave\n\n"
                + "Apoio prestado por: " + enfermeiro + " em " + Tempo.DATA_HORA.format(m.getApoioEm()) + "\n"
                + "Notas do enfermeiro:\n" + notas + "\n\n"
                + "Recomendações:\n- " + String.join("\n- ", m.getRecomendacoes()) + "\n";
        documentos.guardarTexto(m.getIdosoId(), CategoriaDocumento.RELATORIOS,
                "relatorio-cuidados-tensao-" + m.getId() + ".txt", texto);
        notificacoes.enviar(Destinatario.IDOSO, m.getIdosoId(), ref(m),
                "O enfermeiro " + enfermeiro + " registou o apoio prestado. Recomendações: " + String.join("; ", m.getRecomendacoes()));
        return m;
    }

    public List<MedicaoTensao> historico(Long idosoId) {
        idosos.obter(idosoId);
        return medicoes.filtrar(m -> m.getIdosoId().equals(idosoId));
    }

    public List<MedicaoTensao> aguardamApoio() {
        return medicoes.filtrar(m -> m.getEstadoApoio() == EstadoApoioTensao.AGUARDA_APOIO);
    }

    public MedicaoTensao ultima(Long idosoId) {
        List<MedicaoTensao> h = historico(idosoId);
        return h.isEmpty() ? null : h.get(h.size() - 1);
    }

    private static List<String> gerarRelatorioCuidados(Parametros p, int sistolica, int diastolica) {
        if (sistolica < p.getTensaoSistolicaBaixa() || diastolica < p.getTensaoDiastolicaBaixa()) {
            return List.of("Beber água", "Levantar-se devagar", "Repetir a medição dentro de 30 minutos");
        }
        return List.of("Descansar 15 minutos sentado", "Evitar sal e cafeína",
                "Confirmar que tomou a medicação prescrita", "Repetir a medição dentro de 30 minutos");
    }

    private static String ref(MedicaoTensao m) {
        return "TENSAO#" + m.getId();
    }
}
