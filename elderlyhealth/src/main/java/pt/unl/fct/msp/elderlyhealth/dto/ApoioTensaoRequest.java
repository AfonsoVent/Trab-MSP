package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotBlank;

public record ApoioTensaoRequest(@NotBlank String notas) {
}
