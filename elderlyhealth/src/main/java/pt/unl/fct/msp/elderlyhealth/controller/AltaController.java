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
import pt.unl.fct.msp.elderlyhealth.dto.IniciarAltaRequest;
import pt.unl.fct.msp.elderlyhealth.dto.ValidarAltaRequest;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.ProcessoAlta;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.service.AltaService;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;

@RestController
@RequestMapping("/api/altas")
public class AltaController {
    private final AltaService servico;

    public AltaController(AltaService servico) {
        this.servico = servico;
    }

    @GetMapping
    public List<ProcessoAlta> listar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u) {
        AuthService.exigirClinico(u);
        return servico.listar();
    }

    @GetMapping("/pendencias/{idosoId}")
    public List<String> pendencias(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long idosoId) {
        AuthService.exigirClinico(u);
        return servico.pendenciasClinicas(idosoId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProcessoAlta iniciar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @Valid @RequestBody IniciarAltaRequest pedido) {
        AuthService.exigirPapel(u, Papel.ENFERMEIRO);
        return servico.iniciar(u, pedido.idosoId(), pedido.notaClinica(), pedido.receitas(), pedido.recomendacoes());
    }

    @PostMapping("/{id}/validacao")
    public ProcessoAlta validar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id, @RequestBody ValidarAltaRequest pedido) {
        AuthService.exigirAdmin(u);
        return servico.validar(u, id, pedido == null ? null : pedido.pendenciasAdministrativas());
    }

    @PostMapping("/{id}/pre-alta")
    public ProcessoAlta confirmarPreAlta(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id) {
        AuthService.exigirPapel(u, Papel.ENFERMEIRO);
        return servico.confirmarPreAlta(u, id);
    }

    @PostMapping("/{id}/assinatura")
    public ProcessoAlta assinar(@RequestAttribute(AuthInterceptor.ATRIBUTO_UTILIZADOR) Utilizador u, @PathVariable Long id) {
        AuthService.exigirPapel(u, Papel.ENFERMEIRO);
        return servico.assinar(u, id);
    }
}
