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
import pt.unl.fct.msp.elderlyhealth.dto.FogaoLigadoRequest;
import pt.unl.fct.msp.elderlyhealth.dto.NotaRequest;
import pt.unl.fct.msp.elderlyhealth.exception.AcessoNegadoException;
import pt.unl.fct.msp.elderlyhealth.model.OcorrenciaFogao;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.FogaoService;

@RestController
@RequestMapping("/api/fogao")
public class FogaoController {
    private final FogaoService servico;

    public FogaoController(FogaoService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<OcorrenciaFogao> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        boolean todos = u.getPapel().isClinico() || u.getPapel() == Papel.SEGURANCA;
        if (!todos && !u.getPapel().isUtente()) {
            throw new AcessoNegadoException("O seu perfil não acompanha o fogão");
        }
        return servico.listar().stream().filter(o -> todos || u.getIdosoIds().contains(o.getIdosoId())).toList();
    }

    @PostMapping("/ligado")
    @ResponseStatus(HttpStatus.CREATED)
    public OcorrenciaFogao ligado(@RequestAttribute(name = AuthInterceptor.ATRIBUTO_UTILIZADOR, required = false) Utilizador u,
                                  @Valid @RequestBody FogaoLigadoRequest pedido) {
        if (u != null) {
            AuthService.exigirClinico(u);
        }
        return servico.ligado(pedido.idosoId(), pedido.utensilio());
    }

    @PostMapping("/{id}/desligado")
    public OcorrenciaFogao desligado(@RequestAttribute(name = AuthInterceptor.ATRIBUTO_UTILIZADOR, required = false) Utilizador u,
                                     @PathVariable Long id) {
        if (u != null && !u.getPapel().isClinico()) {
            AuthService.exigirPapel(u, Papel.IDOSO);
            AuthService.exigirAcessoIdoso(u, servico.obter(id).getIdosoId());
        }
        return servico.desligadoPeloUtilizador(id);
    }

    @PostMapping("/{id}/estabilizacao")
    public OcorrenciaFogao estabilizar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id, @RequestBody NotaRequest pedido) {
        AuthService.exigirPapel(u, Papel.SEGURANCA, Papel.ADMIN);
        return servico.estabilizar(id, u.getNome(), pedido == null ? null : pedido.nota());
    }
}
