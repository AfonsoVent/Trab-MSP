package pt.unl.fct.msp.elderlyhealth.dto;

import jakarta.validation.constraints.NotNull;

public record RequisicaoJogoRequest(@NotNull Long idosoId, Long jogoId, String nome) {
}
