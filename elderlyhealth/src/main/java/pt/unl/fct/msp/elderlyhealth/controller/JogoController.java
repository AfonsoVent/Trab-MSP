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
import pt.unl.fct.msp.elderlyhealth.dto.DesejoJogoRequest;
import pt.unl.fct.msp.elderlyhealth.dto.NomeRequest;
import pt.unl.fct.msp.elderlyhealth.dto.RequisicaoJogoRequest;
import pt.unl.fct.msp.elderlyhealth.dto.RequisicaoJogoResposta;
import pt.unl.fct.msp.elderlyhealth.model.DesejoJogo;
import pt.unl.fct.msp.elderlyhealth.model.Jogo;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.JogoService;

@RestController
@RequestMapping("/api/jogos")
public class JogoController {
    private final JogoService servico;

    public JogoController(JogoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<Jogo> catalogo(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return servico.catalogo();
    }

    @PostMapping("/requisicoes")
    public RequisicaoJogoResposta requisitar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody RequisicaoJogoRequest pedido) {
        AuthService.exigirAcessoIdoso(u, pedido.idosoId());
        return servico.requisitar(u, pedido.idosoId(), pedido.jogoId(), pedido.nome());
    }

    @PostMapping("/{id}/devolucao")
    public Jogo devolver(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id) {
        return servico.devolver(u, id);
    }

    @GetMapping("/desejos")
    public List<DesejoJogo> desejos(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return servico.desejos(u);
    }

    @PostMapping("/desejos")
    @ResponseStatus(HttpStatus.CREATED)
    public DesejoJogo pedirAdicao(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody DesejoJogoRequest pedido) {
        AuthService.exigirAcessoIdoso(u, pedido.idosoId());
        return servico.pedirAdicao(u, pedido.idosoId(), pedido.nome());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Jogo adicionar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody NomeRequest pedido) {
        AuthService.exigirAdmin(u);
        return servico.adicionar(pedido.nome());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id) {
        AuthService.exigirAdmin(u);
        servico.remover(id);
    }
}
