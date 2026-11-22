package pt.unl.fct.msp.elderlyhealth.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import pt.unl.fct.msp.elderlyhealth.dto.TurnoRequest;
import pt.unl.fct.msp.elderlyhealth.exception.AcessoNegadoException;
import pt.unl.fct.msp.elderlyhealth.model.Turno;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.TurnoService;

@RestController
@RequestMapping("/api/turnos")
public class TurnoController {
    private final TurnoService servico;

    public TurnoController(TurnoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<Turno> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        if (!u.getPapel().isEquipa()) {
            throw new AcessoNegadoException("Os turnos só estão disponíveis para a equipa");
        }
        return servico.listar(u);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Turno propor(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody TurnoRequest pedido) {
        AuthService.exigirAdmin(u);
        return servico.propor(pedido.funcionarioId(), pedido.inicio(), pedido.fim(), pedido.funcao());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id) {
        AuthService.exigirAdmin(u);
        servico.remover(id);
    }
}
