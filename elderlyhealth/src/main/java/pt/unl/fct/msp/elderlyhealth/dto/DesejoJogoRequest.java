package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DesejoJogoRequest(@NotNull Long idosoId, @NotBlank String nome) {
}
