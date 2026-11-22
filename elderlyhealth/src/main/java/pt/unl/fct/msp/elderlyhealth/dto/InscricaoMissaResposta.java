package pt.unl.fct.msp.elderlyhealth.dto;

import pt.unl.fct.msp.elderlyhealth.model.InscricaoMissa;

public record InscricaoMissaResposta(InscricaoMissa inscricao, int vagasRestantes, boolean perguntarConvidados) {
}
