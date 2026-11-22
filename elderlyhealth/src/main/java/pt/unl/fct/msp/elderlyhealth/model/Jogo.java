package pt.unl.fct.msp.elderlyhealth.model;

import java.time.Instant;

import pt.unl.fct.msp.elderlyhealth.repository.Entidade;

public class Jogo implements Entidade {
    private Long id;
    private String nome;
    private EstadoJogo estado = EstadoJogo.DISPONIVEL;
    private Long idosoId;
    private Long utilizadorId;
    private Instant requisitadoEm;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public EstadoJogo getEstado() {
        return estado;
    }

    public void setEstado(EstadoJogo estado) {
        this.estado = estado;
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

    public Instant getRequisitadoEm() {
        return requisitadoEm;
    }

    public void setRequisitadoEm(Instant requisitadoEm) {
        this.requisitadoEm = requisitadoEm;
    }
}
