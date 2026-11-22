package pt.unl.fct.msp.elderlyhealth.model;

import java.time.Instant;

import pt.unl.fct.msp.elderlyhealth.repository.Entidade;

public class OcorrenciaFogao implements Entidade {
    private Long id;
    private Long idosoId;
    private String quarto;
    private EstadoFogao estado;
    private boolean utensilio;
    private MotivoCorteFogao motivo;
    private Instant ligadoEm;
    private Instant desligadoEm;
    private String estabilizadoPor;
    private String nota;
    private Instant estabilizadoEm;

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

    public String getQuarto() {
        return quarto;
    }

    public void setQuarto(String quarto) {
        this.quarto = quarto;
    }

    public EstadoFogao getEstado() {
        return estado;
    }

    public void setEstado(EstadoFogao estado) {
        this.estado = estado;
    }

    public boolean isUtensilio() {
        return utensilio;
    }

    public void setUtensilio(boolean utensilio) {
        this.utensilio = utensilio;
    }

    public MotivoCorteFogao getMotivo() {
        return motivo;
    }

    public void setMotivo(MotivoCorteFogao motivo) {
        this.motivo = motivo;
    }

    public Instant getLigadoEm() {
        return ligadoEm;
    }

    public void setLigadoEm(Instant ligadoEm) {
        this.ligadoEm = ligadoEm;
    }

    public Instant getDesligadoEm() {
        return desligadoEm;
    }

    public void setDesligadoEm(Instant desligadoEm) {
        this.desligadoEm = desligadoEm;
    }

    public String getEstabilizadoPor() {
        return estabilizadoPor;
    }

    public void setEstabilizadoPor(String estabilizadoPor) {
        this.estabilizadoPor = estabilizadoPor;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }

    public Instant getEstabilizadoEm() {
        return estabilizadoEm;
    }

    public void setEstabilizadoEm(Instant estabilizadoEm) {
        this.estabilizadoEm = estabilizadoEm;
    }
}
