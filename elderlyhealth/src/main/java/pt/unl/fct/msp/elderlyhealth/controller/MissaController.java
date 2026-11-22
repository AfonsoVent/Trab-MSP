package pt.unl.fct.msp.elderlyhealth.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import pt.unl.fct.msp.elderlyhealth.config.AuthInterceptor;
import pt.unl.fct.msp.elderlyhealth.dto.ConvidadosRequest;
import pt.unl.fct.msp.elderlyhealth.dto.IdosoRequest;
import pt.unl.fct.msp.elderlyhealth.dto.InscricaoMissaResposta;
import pt.unl.fct.msp.elderlyhealth.dto.MissaRequest;
import pt.unl.fct.msp.elderlyhealth.dto.MissaResumo;
import pt.unl.fct.msp.elderlyhealth.model.Missa;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.MissaService;

@RestController
@RequestMapping("/api/missas")
public class MissaController {
    private final MissaService servico;

    public MissaController(MissaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<MissaResumo> planeadas(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        return servico.planeadas(u);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Missa criar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody MissaRequest pedido) {
        AuthService.exigirAdmin(u);
        return servico.criar(pedido.dataHora(), pedido.local(), pedido.celebrante(), pedido.capacidade());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void apagar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id) {
        AuthService.exigirAdmin(u);
        servico.apagar(id);
    }

    @PostMapping("/{id}/inscricoes")
    @ResponseStatus(HttpStatus.CREATED)
    public InscricaoMissaResposta inscrever(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id, @Valid @RequestBody IdosoRequest pedido) {
        AuthService.exigirAcessoIdoso(u, pedido.idosoId());
        return servico.inscrever(u, id, pedido.idosoId());
    }

    @PutMapping("/inscricoes/{inscricaoId}/convidados")
    public InscricaoMissaResposta convidados(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long inscricaoId, @Valid @RequestBody ConvidadosRequest pedido) {
        return servico.convidados(u, inscricaoId, pedido.quantidade());
    }

    @DeleteMapping("/inscricoes/{inscricaoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long inscricaoId) {
        servico.cancelar(u, inscricaoId);
    }
}
