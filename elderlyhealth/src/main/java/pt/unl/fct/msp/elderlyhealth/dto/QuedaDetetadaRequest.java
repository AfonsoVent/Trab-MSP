package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotNull;

public record QuedaDetetadaRequest(@NotNull Long idosoId, String sensorId) {
}
