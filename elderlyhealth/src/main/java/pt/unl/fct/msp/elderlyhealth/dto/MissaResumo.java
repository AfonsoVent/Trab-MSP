package pt.unl.fct.msp.elderlyhealth.dto;

import java.util.List;

import pt.unl.fct.msp.elderlyhealth.model.InscricaoMissa;
import pt.unl.fct.msp.elderlyhealth.model.Missa;

public record MissaResumo(Missa missa, int vagas, List<InscricaoMissa> inscricoes) {
}
