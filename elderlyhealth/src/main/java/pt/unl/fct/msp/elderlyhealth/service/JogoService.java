package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.dto.RequisicaoJogoResposta;
import pt.unl.fct.msp.elderlyhealth.exception.AcessoNegadoException;
import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.DesejoJogo;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoDesejo;
import pt.unl.fct.msp.elderlyhealth.model.EstadoJogo;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.Jogo;
import pt.unl.fct.msp.elderlyhealth.model.ResultadoRequisicao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.DesejoJogoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.JogoRepository;

@Service
public class JogoService {
    private final JogoRepository jogos;
    private final DesejoJogoRepository desejos;
    private final IdosoService idosos;
    private final NotificacaoService notificacoes;
    private final Clock clock;

    public JogoService(JogoRepository jogos, DesejoJogoRepository desejos, IdosoService idosos,
                       NotificacaoService notificacoes, Clock clock) {
        this.jogos = jogos;
        this.desejos = desejos;
        this.idosos = idosos;
        this.notificacoes = notificacoes;
        this.clock = clock;
    }

    public List<Jogo> catalogo() {
        return jogos.todos().stream().sorted(Comparator.comparing(j -> j.getNome().toLowerCase(Locale.ROOT))).toList();
    }

    public synchronized RequisicaoJogoResposta requisitar(Utilizador u, Long idosoId, Long jogoId, String nome) {
        Idoso idoso = idosos.obterAtivo(idosoId);
        Optional<Jogo> encontrado = jogoId != null ? jogos.procurar(jogoId) : procurarPorNome(nome);
        if (encontrado.isEmpty()) {
            if (jogoId != null) {
                throw new RecursoNaoEncontradoException("Jogo " + jogoId + " não existe");
            }
            if (nome == null || nome.isBlank()) {
                throw new PedidoInvalidoException("Indique o jogo que pretende");
            }
            return new RequisicaoJogoResposta(ResultadoRequisicao.NAO_EXISTE, null, nome.trim(),
                    "O jogo \"" + nome.trim() + "\" não existe no catálogo. Quer pedir que seja adicionado?");
        }
        Jogo j = encontrado.get();
        if (j.getEstado() == EstadoJogo.EM_USO) {
            notificacoes.enviar(Destinatario.UTILIZADOR, idosoId, u.getId(), ref(j), "O jogo " + j.getNome() + " está em uso");
            throw new EstadoInvalidoException("O jogo " + j.getNome() + " está em uso. Tente mais tarde");
        }
        j.setEstado(EstadoJogo.EM_USO);
        j.setIdosoId(idosoId);
        j.setUtilizadorId(u.getId());
        j.setRequisitadoEm(clock.instant());
        jogos.guardar(j);
        notificacoes.enviar(Destinatario.UTILIZADOR, idosoId, u.getId(), ref(j),
                "Reserva confirmada: " + j.getNome() + " para " + idoso.getNome());
        return new RequisicaoJogoResposta(ResultadoRequisicao.RESERVADO, j, j.getNome(),
                "Reserva confirmada: " + j.getNome());
    }

    public synchronized DesejoJogo pedirAdicao(Utilizador u, Long idosoId, String nome) {
        idosos.obterAtivo(idosoId);
        if (nome == null || nome.isBlank() || nome.trim().length() > 80) {
            throw new PedidoInvalidoException("Indique o nome do jogo (até 80 caracteres)");
        }
        if (procurarPorNome(nome).isPresent()) {
            throw new EstadoInvalidoException("Esse jogo já existe no catálogo");
        }
        DesejoJogo d = new DesejoJogo();
        d.setNome(nome.trim());
        d.setIdosoId(idosoId);
        d.setUtilizadorId(u.getId());
        d.setUtilizadorNome(u.getNome());
        d.setEstado(EstadoDesejo.PENDENTE);
        d.setCriadoEm(clock.instant());
        desejos.guardar(d);
        notificacoes.enviar(Destinatario.ADMINISTRACAO, idosoId, "JOGO-DESEJO#" + d.getId(),
                u.getNome() + " pediu que o jogo \"" + d.getNome() + "\" seja adicionado ao catálogo");
        return d;
    }

    public synchronized Jogo devolver(Utilizador u, Long id) {
        Jogo j = obter(id);
        if (j.getEstado() != EstadoJogo.EM_USO) {
            throw new EstadoInvalidoException("O jogo já está disponível");
        }
        if (!u.getPapel().isEquipa() && !u.getId().equals(j.getUtilizadorId())) {
            throw new AcessoNegadoException("Só quem requisitou o jogo o pode devolver");
        }
        j.setEstado(EstadoJogo.DISPONIVEL);
        j.setIdosoId(null);
        j.setUtilizadorId(null);
        j.setRequisitadoEm(null);
        return jogos.guardar(j);
    }

    public synchronized Jogo adicionar(String nome) {
        if (nome == null || nome.isBlank() || nome.trim().length() > 80) {
            throw new PedidoInvalidoException("Indique o nome do jogo (até 80 caracteres)");
        }
        if (procurarPorNome(nome).isPresent()) {
            throw new EstadoInvalidoException("Esse jogo já existe no catálogo");
        }
        Jogo j = new Jogo();
        j.setNome(nome.trim());
        j.setEstado(EstadoJogo.DISPONIVEL);
        jogos.guardar(j);
        desejos.filtrar(d -> d.getEstado() == EstadoDesejo.PENDENTE && d.getNome().equalsIgnoreCase(j.getNome()))
                .forEach(d -> {
                    d.setEstado(EstadoDesejo.ADICIONADO);
                    desejos.guardar(d);
                    notificacoes.enviar(Destinatario.UTILIZADOR, d.getIdosoId(), d.getUtilizadorId(), ref(j),
                            "O jogo \"" + j.getNome() + "\" já está disponível no catálogo");
                });
        return j;
    }

    public synchronized void remover(Long id) {
        Jogo j = obter(id);
        if (j.getEstado() == EstadoJogo.EM_USO) {
            throw new EstadoInvalidoException("Não é possível remover um jogo em uso");
        }
        jogos.remover(id);
    }

    public List<DesejoJogo> desejos(Utilizador u) {
        return desejos.filtrar(d -> u.getPapel().isEquipa() || u.getId().equals(d.getUtilizadorId()));
    }

    public Jogo obter(Long id) {
        return jogos.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Jogo " + id + " não existe"));
    }

    private Optional<Jogo> procurarPorNome(String nome) {
        if (nome == null) {
            return Optional.empty();
        }
        String n = nome.trim();
        return jogos.todos().stream().filter(j -> j.getNome().equalsIgnoreCase(n)).findFirst();
    }

    private static String ref(Jogo j) {
        return "JOGO#" + j.getId();
    }
}
