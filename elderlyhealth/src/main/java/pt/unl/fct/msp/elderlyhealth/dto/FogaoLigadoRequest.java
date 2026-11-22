package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotNull;

public record FogaoLigadoRequest(@NotNull Long idosoId, @NotNull Boolean utensilio) {
}
