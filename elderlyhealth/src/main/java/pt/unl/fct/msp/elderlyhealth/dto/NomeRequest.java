package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotBlank;

public record NomeRequest(@NotBlank String nome) {
}
