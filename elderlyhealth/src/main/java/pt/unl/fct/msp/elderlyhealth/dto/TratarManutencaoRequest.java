package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotNull;

public record TratarManutencaoRequest(@NotNull Boolean resolvido, String nota) {
}
