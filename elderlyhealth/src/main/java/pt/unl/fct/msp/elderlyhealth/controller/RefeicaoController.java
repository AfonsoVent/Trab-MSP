package pt.unl.fct.msp.elderlyhealth.controller;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
import pt.unl.fct.msp.elderlyhealth.dto.DecisaoRequest;
import pt.unl.fct.msp.elderlyhealth.dto.RefeicaoRequest;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.PedidoRefeicao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.RefeicaoService;

@RestController
@RequestMapping("/api/refeicoes")
public class RefeicaoController {
    private final RefeicaoService servico;

    public RefeicaoController(RefeicaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<PedidoRefeicao> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return servico.listar(u);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PedidoRefeicao pedir(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody RefeicaoRequest pedido) {
        AuthService.exigirAcessoIdoso(u, pedido.idosoId());
        return servico.pedir(u, pedido.idosoId(), pedido.restricoes(), pedido.alergias(), pedido.observacoes(),
                pedido.refeicoes(), data(pedido.dataInicio()), data(pedido.dataFim()));
    }

    @PostMapping("/{id}/decisao")
    public PedidoRefeicao decidir(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id, @Valid @RequestBody DecisaoRequest pedido) {
        AuthService.exigirClinico(u);
        return servico.decidir(u, id, pedido.aprovado(), pedido.motivo());
    }

    private static LocalDate data(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(texto.trim());
        } catch (DateTimeParseException e) {
            throw new PedidoInvalidoException("Data inválida: " + texto);
        }
    }
}
