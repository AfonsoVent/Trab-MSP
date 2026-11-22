package pt.unl.fct.msp.elderlyhealth.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MissaRequest(@NotNull LocalDateTime dataHora, @NotBlank String local, String celebrante, @NotNull Integer capacidade) {
}
