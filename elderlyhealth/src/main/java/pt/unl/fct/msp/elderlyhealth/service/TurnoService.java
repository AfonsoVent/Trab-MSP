package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Turno;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.TurnoRepository;

@Service
public class TurnoService {
    private final TurnoRepository turnos;
    private final AuthService auth;
    private final NotificacaoService notificacoes;
    private final ParametrosService parametros;
    private final Clock clock;

    public TurnoService(TurnoRepository turnos, AuthService auth, NotificacaoService notificacoes,
                        ParametrosService parametros, Clock clock) {
        this.turnos = turnos;
        this.auth = auth;
        this.notificacoes = notificacoes;
        this.parametros = parametros;
        this.clock = clock;
    }

    public List<Turno> listar(Utilizador u) {
        return turnos.filtrar(t -> u.getPapel() == Papel.ADMIN
                        || u.getId().equals(t.getFuncionarioId())).stream()
                .sorted(Comparator.comparing(Turno::getInicio)).toList();
    }

    public synchronized Turno propor(Long funcionarioId, LocalDateTime inicio, LocalDateTime fim, String funcao) {
        Utilizador f = auth.obterUtilizador(funcionarioId);
        String motivo = validar(f, inicio, fim);
        if (motivo != null) {
            notificacoes.enviar(Destinatario.ADMINISTRACAO, null, "TURNO", "Turno rejeitado: " + motivo);
            throw new PedidoInvalidoException(motivo);
        }
        Turno t = new Turno();
        t.setFuncionarioId(f.getId());
        t.setFuncionarioNome(f.getNome());
        t.setPapel(f.getPapel());
        t.setInicio(inicio);
        t.setFim(fim);
        t.setFuncao(funcao == null || funcao.isBlank() ? f.getPapel().name() : funcao.trim());
        t.setCriadoEm(clock.instant());
        turnos.guardar(t);
        notificacoes.enviar(Destinatario.FUNCIONARIO, null, f.getId(), "TURNO#" + t.getId(),
                "Novo turno atribuído: " + Tempo.LOCAL.format(inicio) + " – " + Tempo.LOCAL.format(fim) + " (" + t.getFuncao() + ")");
        return t;
    }

    String validar(Utilizador f, LocalDateTime inicio, LocalDateTime fim) {
        if (!f.getPapel().isEquipa()) {
            return f.getNome() + " não é funcionário";
        }
        if (inicio == null || fim == null) {
            return "Indique o início e o fim do turno";
        }
        if (!fim.isAfter(inicio)) {
            return "O fim do turno tem de ser depois do início";
        }
        if (inicio.isBefore(Tempo.agora(clock))) {
            return "Não é possível criar turnos no passado";
        }
        int max = parametros.obter().getTurnoDuracaoMaximaHoras();
        if (Duration.between(inicio, fim).toMinutes() > max * 60L) {
            return "Um turno não pode ultrapassar " + max + " horas";
        }
        boolean sobreposto = turnos.todos().stream().anyMatch(t -> t.getFuncionarioId().equals(f.getId())
                && t.getInicio().isBefore(fim) && inicio.isBefore(t.getFim()));
        if (sobreposto) {
            return f.getNome() + " já tem um turno nesse período";
        }
        return null;
    }

    public synchronized void remover(Long id) {
        Turno t = turnos.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Turno " + id + " não existe"));
        turnos.remover(id);
        notificacoes.enviar(Destinatario.FUNCIONARIO, null, t.getFuncionarioId(), "TURNO#" + id,
                "O turno de " + Tempo.LOCAL.format(t.getInicio()) + " foi removido");
    }
}
