package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotNull;

public record DecisaoRequest(@NotNull Boolean aprovado, String motivo) {
}
