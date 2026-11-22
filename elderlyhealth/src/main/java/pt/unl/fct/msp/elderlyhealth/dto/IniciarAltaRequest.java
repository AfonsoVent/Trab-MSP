package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record IniciarAltaRequest(@NotNull Long idosoId, @NotBlank String notaClinica, String receitas, String recomendacoes) {
}
