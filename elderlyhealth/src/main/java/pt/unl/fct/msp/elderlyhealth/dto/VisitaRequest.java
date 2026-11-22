package pt.unl.fct.msp.elderlyhealth.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

public record VisitaRequest(@NotNull Long idosoId, @NotNull LocalDateTime inicio, @NotNull Integer duracaoMinutos, String visitantes) {
}
