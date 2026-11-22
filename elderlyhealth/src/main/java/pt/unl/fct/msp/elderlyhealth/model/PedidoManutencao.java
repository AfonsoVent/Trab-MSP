package pt.unl.fct.msp.elderlyhealth.model;

import java.time.Instant;

import pt.unl.fct.msp.elderlyhealth.repository.Entidade;

public class PedidoManutencao implements Entidade {
    private Long id;
    private Long autorId;
    private String autorNome;
    private String local;
    private String descricao;
    private PrioridadeManutencao prioridade;
    private EstadoManutencao estado;
    private String tecnico;
    private String nota;
    private Instant criadoEm;
    private Instant tratadoEm;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    public Long getAutorId() {
        return autorId;
    }

    public void setAutorId(Long autorId) {
        this.autorId = autorId;
    }

    public String getAutorNome() {
        return autorNome;
    }

    public void setAutorNome(String autorNome) {
        this.autorNome = autorNome;
    }

    public String getLocal() {
        return local;
    }

    public void setLocal(String local) {
        this.local = local;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public PrioridadeManutencao getPrioridade() {
        return prioridade;
    }

    public void setPrioridade(PrioridadeManutencao prioridade) {
        this.prioridade = prioridade;
    }

    public EstadoManutencao getEstado() {
        return estado;
    }

    public void setEstado(EstadoManutencao estado) {
        this.estado = estado;
    }

    public String getTecnico() {
        return tecnico;
    }

    public void setTecnico(String tecnico) {
        this.tecnico = tecnico;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public void setCriadoEm(Instant criadoEm) {
        this.criadoEm = criadoEm;
    }

    public Instant getTratadoEm() {
        return tratadoEm;
    }

    public void setTratadoEm(Instant tratadoEm) {
        this.tratadoEm = tratadoEm;
    }
}
