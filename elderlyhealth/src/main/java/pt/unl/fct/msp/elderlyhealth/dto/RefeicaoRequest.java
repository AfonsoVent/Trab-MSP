package pt.unl.fct.msp.elderlyhealth.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public record RefeicaoRequest(@NotNull Long idosoId, List<String> restricoes, String alergias, String observacoes, List<String> refeicoes, String dataInicio, String dataFim) {
}
