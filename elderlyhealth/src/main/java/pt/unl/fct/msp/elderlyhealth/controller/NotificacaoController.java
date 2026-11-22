package pt.unl.fct.msp.elderlyhealth.controller;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pt.unl.fct.msp.elderlyhealth.config.AuthInterceptor;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.Notificacao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.NotificacaoService;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {
    private static final Set<Destinatario> UTENTE = Set.of(Destinatario.UTILIZADOR, Destinatario.IDOSO, Destinatario.FAMILIA);

    private final NotificacaoService servico;

    public NotificacaoController(NotificacaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<Notificacao> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @RequestParam(required = false) Destinatario destinatario,
                                    @RequestParam(required = false) Long idosoId) {
        if (idosoId != null) {
            AuthService.exigirAcessoIdoso(u, idosoId);
        }
        return servico.listar(destinatario, idosoId).stream()
                .filter(n -> podeLer(u, n))
                .sorted(Comparator.comparing(Notificacao::getId).reversed())
                .toList();
    }

    static boolean podeLer(Utilizador u, Notificacao n) {
        if (u.getId().equals(n.getUtilizadorId())) {
            return true;
        }
        return switch (u.getPapel()) {
            case ADMIN, ENFERMEIRO -> true;
            case TECNICO -> n.getDestinatario() == Destinatario.TECNICO;
            case SEGURANCA -> n.getDestinatario() == Destinatario.SEGURANCA;
            case FAMILIAR, IDOSO -> n.getIdosoId() != null && u.getIdosoIds().contains(n.getIdosoId())
                    && UTENTE.contains(n.getDestinatario()) && n.getUtilizadorId() == null;
        };
    }
}
