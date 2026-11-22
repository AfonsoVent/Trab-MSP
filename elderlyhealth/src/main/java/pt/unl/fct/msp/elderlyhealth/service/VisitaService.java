package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.AcessoNegadoException;
import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoVisita;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Parametros;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.model.Visita;
import pt.unl.fct.msp.elderlyhealth.repository.ContactoFamiliarRepository;
import pt.unl.fct.msp.elderlyhealth.repository.VisitaRepository;

@Service
public class VisitaService {
    private final VisitaRepository visitas;
    private final ContactoFamiliarRepository contactos;
    private final IdosoService idosos;
    private final NotificacaoService notificacoes;
    private final ParametrosService parametros;
    private final Clock clock;

    public VisitaService(VisitaRepository visitas, ContactoFamiliarRepository contactos, IdosoService idosos,
                         NotificacaoService notificacoes, ParametrosService parametros, Clock clock) {
        this.visitas = visitas;
        this.contactos = contactos;
        this.idosos = idosos;
        this.notificacoes = notificacoes;
        this.parametros = parametros;
        this.clock = clock;
    }

    public boolean pertenceAFamilia(Utilizador u, Long idosoId) {
        return u.getIdosoIds().contains(idosoId) || contactos.filtrar(c -> c.getIdosoId().equals(idosoId)
                && c.getEmail() != null && c.getEmail().trim().equalsIgnoreCase(u.getEmail())).size() > 0;
    }

    public synchronized Visita marcar(Utilizador u, Long idosoId, LocalDateTime inicio, int duracaoMinutos, String visitantes) {
        if (u.getPapel() != Papel.FAMILIAR) {
            throw new AcessoNegadoException("Só um familiar pode marcar visitas");
        }
        Idoso idoso = idosos.obterAtivo(idosoId);
        if (!pertenceAFamilia(u, idosoId)) {
            throw new AcessoNegadoException("A sua conta não pertence à família de " + idoso.getNome());
        }
        String motivo = validar(idosoId, inicio, duracaoMinutos);
        if (motivo != null) {
            notificacoes.enviar(Destinatario.FAMILIA, idosoId, u.getId(), "VISITA", "Não foi possível marcar a visita: " + motivo);
            throw new PedidoInvalidoException(motivo);
        }
        Visita v = new Visita();
        v.setIdosoId(idosoId);
        v.setUtilizadorId(u.getId());
        v.setNomeUtilizador(u.getNome());
        v.setVisitantes(visitantes == null || visitantes.isBlank() ? u.getNome() : visitantes.trim());
        v.setInicio(inicio);
        v.setFim(inicio.plusMinutes(duracaoMinutos));
        v.setEstado(EstadoVisita.MARCADA);
        v.setCriadaEm(clock.instant());
        visitas.guardar(v);
        String quando = Tempo.LOCAL.format(v.getInicio()) + " – " + v.getFim().toLocalTime();
        notificacoes.enviar(Destinatario.FAMILIA, idosoId, u.getId(), ref(v),
                "Visita a " + idoso.getNome() + " marcada para " + quando);
        notificacoes.enviar(Destinatario.ENFERMEIRO, idosoId, ref(v),
                "Nova visita: " + v.getVisitantes() + " visita " + idoso.getNome() + " (quarto " + idoso.getQuarto() + ") em " + quando);
        return v;
    }

    String validar(Long idosoId, LocalDateTime inicio, int duracaoMinutos) {
        Parametros p = parametros.obter();
        LocalDateTime agora = Tempo.agora(clock);
        if (inicio == null) {
            return "Indique a data e a hora da visita";
        }
        LocalDateTime fim = inicio.plusMinutes(duracaoMinutos);
        if (!inicio.isAfter(agora)) {
            return "A visita tem de ser marcada para o futuro";
        }
        if (inicio.isBefore(agora.plusHours(p.getVisitaAntecedenciaMinimaHoras()))) {
            return "As visitas têm de ser marcadas com pelo menos " + p.getVisitaAntecedenciaMinimaHoras() + " horas de antecedência";
        }
        if (inicio.isAfter(agora.plusDays(p.getVisitaMaxDiasAntecedencia()))) {
            return "Só é possível marcar visitas até " + p.getVisitaMaxDiasAntecedencia() + " dias de antecedência";
        }
        if (duracaoMinutos < 15 || duracaoMinutos > p.getVisitaDuracaoMaximaMinutos()) {
            return "A visita tem de durar entre 15 e " + p.getVisitaDuracaoMaximaMinutos() + " minutos";
        }
        LocalDateTime abre = inicio.toLocalDate().atTime(p.getVisitaHoraInicio(), 0);
        LocalDateTime fecha = inicio.toLocalDate().atStartOfDay().plusHours(p.getVisitaHoraFim());
        if (inicio.isBefore(abre) || fim.isAfter(fecha)) {
            return "O horário de visitas é das " + p.getVisitaHoraInicio() + "h às " + p.getVisitaHoraFim() + "h";
        }
        boolean ocupado = visitas.todos().stream().anyMatch(v -> v.getIdosoId().equals(idosoId)
                && v.getEstado() == EstadoVisita.MARCADA && v.getInicio().isBefore(fim) && inicio.isBefore(v.getFim()));
        if (ocupado) {
            return "Já existe uma visita marcada a esta hora";
        }
        return null;
    }

    public synchronized Visita cancelar(Utilizador u, Long id) {
        Visita v = obter(id);
        if (!u.getPapel().isClinico() && !u.getId().equals(v.getUtilizadorId())) {
            throw new AcessoNegadoException("Só quem marcou a visita a pode cancelar");
        }
        if (v.getEstado() != EstadoVisita.MARCADA) {
            throw new EstadoInvalidoException("A visita já foi cancelada");
        }
        v.setEstado(EstadoVisita.CANCELADA);
        v.setCanceladaEm(clock.instant());
        visitas.guardar(v);
        notificacoes.enviar(Destinatario.FAMILIA, v.getIdosoId(), v.getUtilizadorId(), ref(v),
                "A visita de " + Tempo.LOCAL.format(v.getInicio()) + " foi cancelada");
        notificacoes.enviar(Destinatario.ENFERMEIRO, v.getIdosoId(), ref(v),
                "Visita cancelada: " + v.getVisitantes() + " em " + Tempo.LOCAL.format(v.getInicio()));
        return v;
    }

    public Visita obter(Long id) {
        return visitas.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Visita " + id + " não existe"));
    }

    public List<Visita> listar(Utilizador u) {
        return visitas.filtrar(v -> u.getPapel().isClinico() || u.getId().equals(v.getUtilizadorId())
                        || (u.getPapel() == Papel.IDOSO && u.getIdosoIds().contains(v.getIdosoId())))
                .stream().sorted(Comparator.comparing(Visita::getInicio)).toList();
    }

    private static String ref(Visita v) {
        return "VISITA#" + v.getId();
    }
}
