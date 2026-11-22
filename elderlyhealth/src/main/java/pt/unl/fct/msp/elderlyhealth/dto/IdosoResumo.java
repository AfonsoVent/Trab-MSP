package pt.unl.fct.msp.elderlyhealth.dto;

import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.MedicaoTensao;

public record IdosoResumo(Idoso idoso, MedicaoTensao ultimaMedicao, long quedasAtivas, long contactosFamiliares) {
}
