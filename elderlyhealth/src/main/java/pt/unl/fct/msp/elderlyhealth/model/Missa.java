package pt.unl.fct.msp.elderlyhealth.model;

import java.time.LocalDateTime;

import pt.unl.fct.msp.elderlyhealth.repository.Entidade;

public class Missa implements Entidade {
    private Long id;
    private LocalDateTime dataHora;
    private String local;
    private String celebrante;
    private int capacidade;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public String getLocal() {
        return local;
    }

    public void setLocal(String local) {
        this.local = local;
    }

    public String getCelebrante() {
        return celebrante;
    }

    public void setCelebrante(String celebrante) {
        this.celebrante = celebrante;
    }

    public int getCapacidade() {
        return capacidade;
    }

    public void setCapacidade(int capacidade) {
        this.capacidade = capacidade;
    }
}
