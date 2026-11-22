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
import pt.unl.fct.msp.elderlyhealth.dto.ManutencaoRequest;
import pt.unl.fct.msp.elderlyhealth.dto.TratarManutencaoRequest;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.PedidoManutencao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.ManutencaoService;

@RestController
@RequestMapping("/api/manutencao")
public class ManutencaoController {
    private final ManutencaoService servico;

    public ManutencaoController(ManutencaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<PedidoManutencao> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return servico.listar(u);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoManutencao criar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody ManutencaoRequest pedido) {
        return servico.criar(u, pedido.local(), pedido.descricao(), pedido.prioridade());
    }

    @PostMapping("/{id}/tratamento")
    public PedidoManutencao tratar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id, @Valid @RequestBody TratarManutencaoRequest pedido) {
        AuthService.exigirPapel(u, Papel.TECNICO, Papel.ADMIN);
        return servico.tratar(u, id, pedido.resolvido(), pedido.nota());
    }
}
