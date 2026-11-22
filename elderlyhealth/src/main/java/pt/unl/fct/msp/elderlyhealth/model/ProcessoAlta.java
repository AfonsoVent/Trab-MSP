package pt.unl.fct.msp.elderlyhealth.model;

import java.time.Instant;
import java.util.List;

import pt.unl.fct.msp.elderlyhealth.repository.Entidade;

public class ProcessoAlta implements Entidade {
    private Long id;
    private Long idosoId;
    private String iniciadoPor;
    private String notaClinica;
    private String receitas;
    private String recomendacoes;
    private EstadoAlta estado;
    private List<String> pendenciasClinicas;
    private String pendenciasAdministrativas;
    private String validadoPor;
    private String documento;
    private String assinadoPor;
    private Instant iniciadoEm;
    private Instant atualizadoEm;
    private Instant concluidoEm;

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

    public String getIniciadoPor() {
        return iniciadoPor;
    }

    public void setIniciadoPor(String iniciadoPor) {
        this.iniciadoPor = iniciadoPor;
    }

    public String getNotaClinica() {
        return notaClinica;
    }

    public void setNotaClinica(String notaClinica) {
        this.notaClinica = notaClinica;
    }

    public String getReceitas() {
        return receitas;
    }

    public void setReceitas(String receitas) {
        this.receitas = receitas;
    }

    public String getRecomendacoes() {
        return recomendacoes;
    }

    public void setRecomendacoes(String recomendacoes) {
        this.recomendacoes = recomendacoes;
    }

    public EstadoAlta getEstado() {
        return estado;
    }

    public void setEstado(EstadoAlta estado) {
        this.estado = estado;
    }

    public List<String> getPendenciasClinicas() {
        return pendenciasClinicas;
    }

    public void setPendenciasClinicas(List<String> pendenciasClinicas) {
        this.pendenciasClinicas = pendenciasClinicas;
    }

    public String getPendenciasAdministrativas() {
        return pendenciasAdministrativas;
    }

    public void setPendenciasAdministrativas(String pendenciasAdministrativas) {
        this.pendenciasAdministrativas = pendenciasAdministrativas;
    }

    public String getValidadoPor() {
        return validadoPor;
    }

    public void setValidadoPor(String validadoPor) {
        this.validadoPor = validadoPor;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getAssinadoPor() {
        return assinadoPor;
    }

    public void setAssinadoPor(String assinadoPor) {
        this.assinadoPor = assinadoPor;
    }

    public Instant getIniciadoEm() {
        return iniciadoEm;
    }

    public void setIniciadoEm(Instant iniciadoEm) {
        this.iniciadoEm = iniciadoEm;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    public Instant getConcluidoEm() {
        return concluidoEm;
    }

    public void setConcluidoEm(Instant concluidoEm) {
        this.concluidoEm = concluidoEm;
    }
}
