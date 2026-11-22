package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import pt.unl.fct.msp.elderlyhealth.model.Papel;

public record NovoFuncionarioRequest(@NotBlank String nome, @NotBlank String email, @NotBlank String password, @NotNull Papel papel) {
}
