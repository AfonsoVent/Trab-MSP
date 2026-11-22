package pt.unl.fct.msp.elderlyhealth.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import pt.unl.fct.msp.elderlyhealth.repository.Entidade;

public class PedidoRefeicao implements Entidade {
    private Long id;
    private Long idosoId;
    private Long utilizadorId;
    private String utilizadorNome;
    private List<String> restricoes;
    private String alergias;
    private String observacoes;
    private List<String> refeicoes;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private EstadoRefeicao estado;
    private String motivo;
    private String decididoPor;
    private Instant criadoEm;
    private Instant decididoEm;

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

    public String getUtilizadorNome() {
        return utilizadorNome;
    }

    public void setUtilizadorNome(String utilizadorNome) {
        this.utilizadorNome = utilizadorNome;
    }

    public List<String> getRestricoes() {
        return restricoes;
    }

    public void setRestricoes(List<String> restricoes) {
        this.restricoes = restricoes;
    }

    public String getAlergias() {
        return alergias;
    }

    public void setAlergias(String alergias) {
        this.alergias = alergias;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }

    public List<String> getRefeicoes() {
        return refeicoes;
    }

    public void setRefeicoes(List<String> refeicoes) {
        this.refeicoes = refeicoes;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(LocalDate dataInicio) {
        this.dataInicio = dataInicio;
    }

    public LocalDate getDataFim() {
        return dataFim;
    }

    public void setDataFim(LocalDate dataFim) {
        this.dataFim = dataFim;
    }

    public EstadoRefeicao getEstado() {
        return estado;
    }

    public void setEstado(EstadoRefeicao estado) {
        this.estado = estado;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getDecididoPor() {
        return decididoPor;
    }

    public void setDecididoPor(String decididoPor) {
        this.decididoPor = decididoPor;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    public Instant getDecididoEm() {
        return decididoEm;
    }

    public void setDecididoEm(Instant decididoEm) {
        this.decididoEm = decididoEm;
    }
}
