package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoFogao;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.MotivoCorteFogao;
import pt.unl.fct.msp.elderlyhealth.model.OcorrenciaFogao;
import pt.unl.fct.msp.elderlyhealth.repository.OcorrenciaFogaoRepository;

@Service
public class FogaoService {
    private final OcorrenciaFogaoRepository ocorrencias;
    private final IdosoService idosos;
    private final NotificacaoService notificacoes;
    private final ParametrosService parametros;
    private final Clock clock;

    public FogaoService(OcorrenciaFogaoRepository ocorrencias, IdosoService idosos, NotificacaoService notificacoes,
                        ParametrosService parametros, Clock clock) {
        this.ocorrencias = ocorrencias;
        this.idosos = idosos;
        this.notificacoes = notificacoes;
        this.parametros = parametros;
        this.clock = clock;
    }

    public synchronized OcorrenciaFogao ligado(Long idosoId, boolean utensilio) {
        Idoso idoso = idosos.obterAtivo(idosoId);
        boolean jaLigado = ocorrencias.todos().stream()
                .anyMatch(o -> o.getIdosoId().equals(idosoId) && o.getEstado() == EstadoFogao.EM_USO);
        if (jaLigado) {
            throw new EstadoInvalidoException("O fogão do quarto " + idoso.getQuarto() + " já está ligado");
        }
        OcorrenciaFogao o = new OcorrenciaFogao();
        o.setIdosoId(idosoId);
        o.setQuarto(idoso.getQuarto());
        o.setUtensilio(utensilio);
        o.setEstado(EstadoFogao.EM_USO);
        o.setLigadoEm(clock.instant());
        ocorrencias.guardar(o);
        if (!utensilio) {
            return desligarAutomaticamente(o, MotivoCorteFogao.SEM_UTENSILIO);
        }
        return o;
    }

    public synchronized OcorrenciaFogao desligadoPeloUtilizador(Long id) {
        OcorrenciaFogao o = obter(id);
        verificar(o);
        if (o.getEstado() != EstadoFogao.EM_USO) {
            throw new EstadoInvalidoException("O fogão já não está em uso");
        }
        o.setEstado(EstadoFogao.DESLIGADO_PELO_UTILIZADOR);
        o.setDesligadoEm(clock.instant());
        return ocorrencias.guardar(o);
    }

    public synchronized OcorrenciaFogao estabilizar(Long id, String responsavel, String nota) {
        OcorrenciaFogao o = obter(id);
        if (o.getEstado() != EstadoFogao.AGUARDA_SEGURANCA) {
            throw new EstadoInvalidoException("Esta ocorrência não está à espera da segurança");
        }
        o.setEstado(EstadoFogao.ESTABILIZADO);
        o.setEstabilizadoPor(responsavel);
        o.setNota(nota == null ? "" : nota.trim());
        o.setEstabilizadoEm(clock.instant());
        ocorrencias.guardar(o);
        notificacoes.enviar(Destinatario.IDOSO, o.getIdosoId(), ref(o), "A segurança confirmou que o problema do fogão está resolvido");
        return o;
    }

    public synchronized void verificarTempo() {
        ocorrencias.todos().forEach(this::verificar);
    }

    public synchronized List<OcorrenciaFogao> listar() {
        verificarTempo();
        return ocorrencias.todos().stream().sorted(Comparator.comparing(OcorrenciaFogao::getLigadoEm).reversed()).toList();
    }

    public OcorrenciaFogao obter(Long id) {
        return ocorrencias.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Ocorrência " + id + " não existe"));
    }

    private void verificar(OcorrenciaFogao o) {
        Duration limite = Duration.ofMinutes(parametros.obter().getFogaoMinutos());
        if (o.getEstado() == EstadoFogao.EM_USO && clock.instant().isAfter(o.getLigadoEm().plus(limite))) {
            desligarAutomaticamente(o, MotivoCorteFogao.TEMPO_EXCEDIDO);
        }
    }

    private OcorrenciaFogao desligarAutomaticamente(OcorrenciaFogao o, MotivoCorteFogao motivo) {
        Idoso idoso = idosos.obter(o.getIdosoId());
        o.setMotivo(motivo);
        o.setDesligadoEm(clock.instant());
        o.setEstado(EstadoFogao.AGUARDA_SEGURANCA);
        ocorrencias.guardar(o);
        String razao = motivo == MotivoCorteFogao.SEM_UTENSILIO ? "foi ligado sem nenhum utensílio"
                : "esteve ligado mais de " + parametros.obter().getFogaoMinutos() + " minutos";
        notificacoes.enviar(Destinatario.IDOSO, o.getIdosoId(), ref(o),
                "ALERTA SONORO: o fogão " + razao + " e foi desligado automaticamente (gás e energia cortados)");
        notificacoes.enviar(Destinatario.SEGURANCA, o.getIdosoId(), ref(o),
                "Fogão desligado automaticamente no quarto " + o.getQuarto() + " (" + idoso.getNome() + "): " + razao
                        + ". Verifique o local e confirme que o problema está estabilizado.");
        return o;
    }

    private static String ref(OcorrenciaFogao o) {
        return "FOGAO#" + o.getId();
    }
}
