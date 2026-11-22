package pt.unl.fct.msp.elderlyhealth.dto;

import pt.unl.fct.msp.elderlyhealth.model.Jogo;
import pt.unl.fct.msp.elderlyhealth.model.ResultadoRequisicao;

public record RequisicaoJogoResposta(ResultadoRequisicao resultado, Jogo jogo, String nome, String mensagem) {
}
