package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.dto.InscricaoMissaResposta;
import pt.unl.fct.msp.elderlyhealth.dto.MissaResumo;
import pt.unl.fct.msp.elderlyhealth.exception.AcessoNegadoException;
import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.InscricaoMissa;
import pt.unl.fct.msp.elderlyhealth.model.Missa;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.InscricaoMissaRepository;
import pt.unl.fct.msp.elderlyhealth.repository.MissaRepository;

@Service
public class MissaService {
    private final MissaRepository missas;
    private final InscricaoMissaRepository inscricoes;
    private final IdosoService idosos;
    private final NotificacaoService notificacoes;
    private final Clock clock;

    public MissaService(MissaRepository missas, InscricaoMissaRepository inscricoes, IdosoService idosos,
                        NotificacaoService notificacoes, Clock clock) {
        this.missas = missas;
        this.inscricoes = inscricoes;
        this.idosos = idosos;
        this.notificacoes = notificacoes;
        this.clock = clock;
    }

    public synchronized Missa criar(LocalDateTime dataHora, String local, String celebrante, int capacidade) {
        if (dataHora == null || !dataHora.isAfter(Tempo.agora(clock))) {
            throw new PedidoInvalidoException("A missa tem de ser marcada para o futuro");
        }
        if (capacidade < 1 || capacidade > 500) {
            throw new PedidoInvalidoException("A capacidade tem de estar entre 1 e 500 lugares");
        }
        if (local == null || local.isBlank()) {
            throw new PedidoInvalidoException("Indique o local da missa");
        }
        Missa m = new Missa();
        m.setDataHora(dataHora);
        m.setLocal(local.trim());
        m.setCelebrante(celebrante == null ? "" : celebrante.trim());
        m.setCapacidade(capacidade);
        return missas.guardar(m);
    }

    public synchronized void apagar(Long id) {
        Missa m = obter(id);
        inscricoes.filtrar(i -> i.getMissaId().equals(id)).forEach(i -> {
            notificacoes.enviar(Destinatario.FAMILIA, i.getIdosoId(), i.getUtilizadorId(), ref(m),
                    "A missa de " + Tempo.LOCAL.format(m.getDataHora()) + " foi cancelada");
            inscricoes.remover(i.getId());
        });
        missas.remover(id);
    }

    public List<MissaResumo> planeadas(Utilizador u) {
        LocalDateTime agora = Tempo.agora(clock);
        return missas.filtrar(m -> m.getDataHora().isAfter(agora)).stream()
                .sorted(Comparator.comparing(Missa::getDataHora))
                .map(m -> new MissaResumo(m, vagas(m), inscricoes.filtrar(i -> i.getMissaId().equals(m.getId())
                        && (u.getPapel().isClinico() || u.getIdosoIds().contains(i.getIdosoId())
                        || u.getId().equals(i.getUtilizadorId())))))
                .toList();
    }

    public synchronized InscricaoMissaResposta inscrever(Utilizador u, Long missaId, Long idosoId) {
        Missa m = obter(missaId);
        Idoso idoso = idosos.obterAtivo(idosoId);
        if (!m.getDataHora().isAfter(Tempo.agora(clock))) {
            throw new EstadoInvalidoException("Esta missa já decorreu");
        }
        if (!inscricoes.filtrar(i -> i.getMissaId().equals(missaId) && i.getIdosoId().equals(idosoId)).isEmpty()) {
            throw new EstadoInvalidoException(idoso.getNome() + " já está inscrito(a) nesta missa");
        }
        int vagas = vagas(m);
        if (vagas == 0) {
            throw new EstadoInvalidoException("Não há vagas para a missa de " + Tempo.LOCAL.format(m.getDataHora()));
        }
        InscricaoMissa i = new InscricaoMissa();
        i.setMissaId(missaId);
        i.setIdosoId(idosoId);
        i.setUtilizadorId(u.getId());
        i.setCriadaEm(clock.instant());
        inscricoes.guardar(i);
        notificacoes.enviar(Destinatario.FAMILIA, idosoId, u.getId(), ref(m),
                idoso.getNome() + " ficou inscrito(a) na missa de " + Tempo.LOCAL.format(m.getDataHora()) + " (" + m.getLocal() + ")");
        int restantes = vagas - 1;
        return new InscricaoMissaResposta(i, restantes, restantes > 0);
    }

    public synchronized InscricaoMissaResposta convidados(Utilizador u, Long inscricaoId, int quantidade) {
        InscricaoMissa i = inscricoes.procurar(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição " + inscricaoId + " não existe"));
        if (!u.getPapel().isClinico() && !u.getId().equals(i.getUtilizadorId())) {
            throw new AcessoNegadoException("Só quem fez a inscrição a pode alterar");
        }
        if (quantidade < 0) {
            throw new PedidoInvalidoException("Quantidade de convidados inválida");
        }
        Missa m = obter(i.getMissaId());
        int disponiveis = vagas(m) + i.getConvidados();
        if (quantidade > disponiveis) {
            throw new EstadoInvalidoException("Só há " + disponiveis + " lugar(es) disponível(eis) para convidados");
        }
        i.setConvidados(quantidade);
        inscricoes.guardar(i);
        if (quantidade > 0) {
            notificacoes.enviar(Destinatario.FAMILIA, i.getIdosoId(), u.getId(), ref(m),
                    quantidade + " convidado(s) registado(s) para a missa de " + Tempo.LOCAL.format(m.getDataHora()));
        }
        return new InscricaoMissaResposta(i, vagas(m), false);
    }

    public synchronized void cancelar(Utilizador u, Long inscricaoId) {
        InscricaoMissa i = inscricoes.procurar(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição " + inscricaoId + " não existe"));
        if (!u.getPapel().isClinico() && !u.getId().equals(i.getUtilizadorId())) {
            throw new AcessoNegadoException("Só quem fez a inscrição a pode cancelar");
        }
        inscricoes.remover(inscricaoId);
    }

    public int vagas(Missa m) {
        int ocupados = inscricoes.filtrar(i -> i.getMissaId().equals(m.getId())).stream()
                .mapToInt(i -> 1 + i.getConvidados()).sum();
        return Math.max(0, m.getCapacidade() - ocupados);
    }

    public Missa obter(Long id) {
        return missas.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Missa " + id + " não existe"));
    }

    private static String ref(Missa m) {
        return "MISSA#" + m.getId();
    }
}
