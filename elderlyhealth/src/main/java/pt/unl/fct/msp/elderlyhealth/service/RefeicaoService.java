package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoRefeicao;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.PedidoRefeicao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.PedidoRefeicaoRepository;

@Service
public class RefeicaoService {
    public static final Set<String> REFEICOES = Set.of("PEQUENO_ALMOCO", "ALMOCO", "LANCHE", "JANTAR");
    public static final Set<String> RESTRICOES = Set.of("SEM_GLUTEN", "SEM_LACTOSE", "SEM_SAL", "DIABETICA",
            "VEGETARIANA", "PASTOSA", "HIPOCALORICA");

    private final PedidoRefeicaoRepository pedidos;
    private final IdosoService idosos;
    private final NotificacaoService notificacoes;
    private final Clock clock;

    public RefeicaoService(PedidoRefeicaoRepository pedidos, IdosoService idosos,
                           NotificacaoService notificacoes, Clock clock) {
        this.pedidos = pedidos;
        this.idosos = idosos;
        this.notificacoes = notificacoes;
        this.clock = clock;
    }

    public synchronized PedidoRefeicao pedir(Utilizador u, Long idosoId, List<String> restricoes, String alergias,
                                             String observacoes, List<String> refeicoes, LocalDate inicio, LocalDate fim) {
        Idoso idoso = idosos.obterAtivo(idosoId);
        List<String> r = restricoes == null ? List.of() : List.copyOf(restricoes);
        List<String> ref = refeicoes == null ? List.of() : List.copyOf(refeicoes);
        List<String> erros = new ArrayList<>();
        if (r.isEmpty() && (alergias == null || alergias.isBlank())) {
            erros.add("Indique pelo menos uma restrição alimentar ou alergia");
        }
        if (!RESTRICOES.containsAll(r)) {
            erros.add("Restrição alimentar desconhecida");
        }
        if (ref.isEmpty() || !REFEICOES.containsAll(ref)) {
            erros.add("Escolha as refeições a que se aplica");
        }
        LocalDate hoje = Tempo.hoje(clock);
        if (inicio == null || fim == null) {
            erros.add("Indique o período do pedido");
        } else {
            if (inicio.isBefore(hoje)) {
                erros.add("A data de início não pode ser no passado");
            }
            if (fim.isBefore(inicio)) {
                erros.add("A data de fim tem de ser igual ou posterior à de início");
            } else if (ChronoUnit.DAYS.between(inicio, fim) > 90) {
                erros.add("O período não pode ultrapassar 90 dias");
            }
        }
        if (!erros.isEmpty()) {
            throw new PedidoInvalidoException("Formulário inválido: " + String.join("; ", erros));
        }
        PedidoRefeicao p = new PedidoRefeicao();
        p.setIdosoId(idosoId);
        p.setUtilizadorId(u.getId());
        p.setUtilizadorNome(u.getNome());
        p.setRestricoes(r);
        p.setAlergias(alergias == null ? "" : alergias.trim());
        p.setObservacoes(observacoes == null ? "" : observacoes.trim());
        p.setRefeicoes(ref);
        p.setDataInicio(inicio);
        p.setDataFim(fim);
        p.setEstado(EstadoRefeicao.AGUARDA_ENFERMEIRO);
        p.setCriadoEm(clock.instant());
        pedidos.guardar(p);
        notificacoes.enviar(Destinatario.ENFERMEIRO, idosoId, refDe(p),
                "Pedido de refeição especial para " + idoso.getNome() + " (quarto " + idoso.getQuarto() + ") aguarda aprovação");
        return p;
    }

    public synchronized PedidoRefeicao decidir(Utilizador enfermeiro, Long id, boolean aprovado, String motivo) {
        PedidoRefeicao p = obter(id);
        if (p.getEstado() != EstadoRefeicao.AGUARDA_ENFERMEIRO) {
            throw new EstadoInvalidoException("Este pedido já foi decidido");
        }
        if (!aprovado && (motivo == null || motivo.isBlank())) {
            throw new PedidoInvalidoException("Indique o motivo da rejeição");
        }
        p.setEstado(aprovado ? EstadoRefeicao.APROVADO : EstadoRefeicao.REJEITADO);
        p.setMotivo(motivo == null ? null : motivo.trim());
        p.setDecididoPor(enfermeiro.getNome());
        p.setDecididoEm(clock.instant());
        pedidos.guardar(p);
        String nome = idosos.obter(p.getIdosoId()).getNome();
        String texto = aprovado ? "O pedido de refeição especial para " + nome + " foi aprovado. O refeitório já foi informado."
                : "O pedido de refeição especial para " + nome + " foi rejeitado: " + p.getMotivo();
        notificacoes.enviar(Destinatario.UTILIZADOR, p.getIdosoId(), p.getUtilizadorId(), refDe(p), texto);
        notificacoes.enviar(Destinatario.IDOSO, p.getIdosoId(), refDe(p), texto);
        return p;
    }

    public PedidoRefeicao obter(Long id) {
        return pedidos.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Pedido de refeição " + id + " não existe"));
    }

    public List<PedidoRefeicao> listar(Utilizador u) {
        return pedidos.filtrar(p -> u.getPapel().isClinico() || u.getId().equals(p.getUtilizadorId())
                        || u.getIdosoIds().contains(p.getIdosoId())).stream()
                .sorted(Comparator.comparing(PedidoRefeicao::getCriadoEm).reversed()).toList();
    }

    public long pendentes(Long idosoId) {
        return pedidos.filtrar(p -> p.getIdosoId().equals(idosoId) && p.getEstado() == EstadoRefeicao.AGUARDA_ENFERMEIRO).size();
    }

    private static String refDe(PedidoRefeicao p) {
        return "REFEICAO#" + p.getId();
    }
}
