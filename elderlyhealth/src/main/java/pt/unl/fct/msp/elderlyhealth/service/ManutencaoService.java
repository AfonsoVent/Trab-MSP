package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoManutencao;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.PedidoManutencao;
import pt.unl.fct.msp.elderlyhealth.model.PrioridadeManutencao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.PedidoManutencaoRepository;

@Service
public class ManutencaoService {
    private final PedidoManutencaoRepository pedidos;
    private final NotificacaoService notificacoes;
    private final Clock clock;

    public ManutencaoService(PedidoManutencaoRepository pedidos, NotificacaoService notificacoes, Clock clock) {
        this.pedidos = pedidos;
        this.notificacoes = notificacoes;
        this.clock = clock;
    }

    public synchronized PedidoManutencao criar(Utilizador u, String local, String descricao, PrioridadeManutencao prioridade) {
        if (local == null || local.isBlank()) {
            throw new PedidoInvalidoException("Indique o local do problema");
        }
        if (descricao == null || descricao.trim().length() < 5) {
            throw new PedidoInvalidoException("Descreva o problema (pelo menos 5 caracteres)");
        }
        PedidoManutencao p = new PedidoManutencao();
        p.setAutorId(u.getId());
        p.setAutorNome(u.getNome());
        p.setLocal(local.trim());
        p.setDescricao(descricao.trim());
        p.setPrioridade(prioridade == null ? PrioridadeManutencao.MEDIA : prioridade);
        p.setEstado(EstadoManutencao.AGUARDA_TECNICO);
        p.setCriadoEm(clock.instant());
        pedidos.guardar(p);
        notificacoes.enviar(Destinatario.TECNICO, null, ref(p),
                "Novo pedido de manutenção (" + p.getPrioridade() + ") em " + p.getLocal() + ": " + p.getDescricao());
        return p;
    }

    public synchronized PedidoManutencao tratar(Utilizador tecnico, Long id, boolean resolvido, String nota) {
        PedidoManutencao p = obter(id);
        if (p.getEstado() != EstadoManutencao.AGUARDA_TECNICO) {
            throw new EstadoInvalidoException("Este pedido já foi tratado");
        }
        if (!resolvido && (nota == null || nota.isBlank())) {
            throw new PedidoInvalidoException("Explique porque é que o pedido é inválido");
        }
        p.setEstado(resolvido ? EstadoManutencao.RESOLVIDO : EstadoManutencao.INVALIDO);
        p.setTecnico(tecnico.getNome());
        p.setNota(nota == null ? null : nota.trim());
        p.setTratadoEm(clock.instant());
        pedidos.guardar(p);
        notificacoes.enviar(Destinatario.UTILIZADOR, null, p.getAutorId(), ref(p),
                resolvido ? "O seu pedido de manutenção em " + p.getLocal() + " foi resolvido"
                        : "O seu pedido de manutenção em " + p.getLocal() + " foi cancelado: " + p.getNota());
        return p;
    }

    public PedidoManutencao obter(Long id) {
        return pedidos.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Pedido de manutenção " + id + " não existe"));
    }

    public List<PedidoManutencao> listar(Utilizador u) {
        boolean todos = u.getPapel() == Papel.TECNICO || u.getPapel() == Papel.ADMIN;
        return pedidos.filtrar(p -> todos || u.getId().equals(p.getAutorId())).stream()
                .sorted(Comparator.comparing(PedidoManutencao::getCriadoEm).reversed()).toList();
    }

    private static String ref(PedidoManutencao p) {
        return "MANUTENCAO#" + p.getId();
    }
}
