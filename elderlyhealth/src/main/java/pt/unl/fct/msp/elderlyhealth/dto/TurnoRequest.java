package pt.unl.fct.msp.elderlyhealth.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;

public record TurnoRequest(@NotNull Long funcionarioId, @NotNull LocalDateTime inicio, @NotNull LocalDateTime fim, String funcao) {
}
