package pt.unl.fct.msp.elderlyhealth.model;

import java.time.Instant;
import java.time.LocalDateTime;

import pt.unl.fct.msp.elderlyhealth.repository.Entidade;

public class Visita implements Entidade {
    private Long id;
    private Long idosoId;
    private Long utilizadorId;
    private String nomeUtilizador;
    private String visitantes;
    private LocalDateTime inicio;
    private LocalDateTime fim;
    private EstadoVisita estado;
    private Instant criadaEm;
    private Instant canceladaEm;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdosoId() {
        return idosoId;
    }

    public void setIdosoId(Long idosoId) {
        this.idosoId = idosoId;
    }

    public Long getUtilizadorId() {
        return utilizadorId;
    }

    public void setUtilizadorId(Long utilizadorId) {
        this.utilizadorId = utilizadorId;
    }

    public String getNomeUtilizador() {
        return nomeUtilizador;
    }

    public void setNomeUtilizador(String nomeUtilizador) {
        this.nomeUtilizador = nomeUtilizador;
    }

    public String getVisitantes() {
        return visitantes;
    }

    public void setVisitantes(String visitantes) {
        this.visitantes = visitantes;
    }

    public LocalDateTime getInicio() {
        return inicio;
    }

    public void setInicio(LocalDateTime inicio) {
        this.inicio = inicio;
    }

    public LocalDateTime getFim() {
        return fim;
    }

    public void setFim(LocalDateTime fim) {
        this.fim = fim;
    }

    public EstadoVisita getEstado() {
        return estado;
    }

    public void setEstado(EstadoVisita estado) {
        this.estado = estado;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public void setCriadaEm(Instant criadaEm) {
        this.criadaEm = criadaEm;
    }

    public Instant getCanceladaEm() {
        return canceladaEm;
    }

    public void setCanceladaEm(Instant canceladaEm) {
        this.canceladaEm = canceladaEm;
    }
}
