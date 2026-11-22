package pt.unl.fct.msp.elderlyhealth.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pt.unl.fct.msp.elderlyhealth.config.AuthInterceptor;
import pt.unl.fct.msp.elderlyhealth.dto.VisitaRequest;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.model.Visita;
import pt.unl.fct.msp.elderlyhealth.service.VisitaService;

@RestController
@RequestMapping("/api/visitas")
public class VisitaController {
    private final VisitaService servico;

    public VisitaController(VisitaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<Visita> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return servico.listar(u);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Visita marcar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody VisitaRequest pedido) {
        return servico.marcar(u, pedido.idosoId(), pedido.inicio(), pedido.duracaoMinutos(), pedido.visitantes());
    }

    @PostMapping("/{id}/cancelamento")
    public Visita cancelar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id) {
        return servico.cancelar(u, id);
    }
}
