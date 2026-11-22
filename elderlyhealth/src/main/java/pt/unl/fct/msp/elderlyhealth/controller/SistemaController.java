package pt.unl.fct.msp.elderlyhealth.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pt.unl.fct.msp.elderlyhealth.config.AuthInterceptor;
import pt.unl.fct.msp.elderlyhealth.dto.EstadoMonitorizacao;
import pt.unl.fct.msp.elderlyhealth.dto.NovoFuncionarioRequest;
import pt.unl.fct.msp.elderlyhealth.dto.UtilizadorResposta;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Parametros;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.MonitorizacaoService;
import pt.unl.fct.msp.elderlyhealth.service.ParametrosService;

@RestController
@RequestMapping("/api")
public class SistemaController {
    private final ParametrosService parametros;
    private final MonitorizacaoService monitorizacao;
    private final AuthService auth;

    public SistemaController(ParametrosService parametros, MonitorizacaoService monitorizacao, AuthService auth) {
        this.parametros = parametros;
        this.monitorizacao = monitorizacao;
        this.auth = auth;
    }

    @GetMapping("/parametros")
    public Parametros parametros(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return parametros.obter();
    }

    @PutMapping("/parametros")
    public Parametros atualizar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @RequestBody Parametros novos) {
        AuthService.exigirAdmin(u);
        return parametros.atualizar(novos);
    }

    @GetMapping("/monitorizacao")
    public EstadoMonitorizacao monitorizacao(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return monitorizacao.estado();
    }

    @GetMapping("/funcionarios")
    public List<UtilizadorResposta> funcionarios(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        AuthService.exigirAdmin(u);
        return auth.equipa().stream().map(UtilizadorResposta::de).toList();
    }

    @PostMapping("/funcionarios")
    @ResponseStatus(HttpStatus.CREATED)
    public UtilizadorResposta criarFuncionario(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody NovoFuncionarioRequest pedido) {
        AuthService.exigirAdmin(u);
        if (!pedido.papel().isEquipa()) {
            throw new PedidoInvalidoException("Escolha um perfil da equipa");
        }
        return UtilizadorResposta.de(auth.criarConta(pedido.nome(), pedido.email(), pedido.password(), pedido.papel()));
    }
}
