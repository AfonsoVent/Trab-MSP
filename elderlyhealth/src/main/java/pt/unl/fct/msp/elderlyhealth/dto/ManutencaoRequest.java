package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotBlank;
import pt.unl.fct.msp.elderlyhealth.model.PrioridadeManutencao;

public record ManutencaoRequest(@NotBlank String local, @NotBlank String descricao, PrioridadeManutencao prioridade) {
}
