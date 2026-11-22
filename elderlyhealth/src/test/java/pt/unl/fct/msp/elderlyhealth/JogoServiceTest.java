package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.dto.RequisicaoJogoResposta;
import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoDesejo;
import pt.unl.fct.msp.elderlyhealth.model.EstadoJogo;
import pt.unl.fct.msp.elderlyhealth.model.Jogo;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.ResultadoRequisicao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;

class JogoServiceTest {
    @Test
    void reservaEmUsoEListaDeDesejos() {
        Fixtures f = new Fixtures();
        Long maria = f.criarIdoso().getId();
        Utilizador joao = f.conta("Joao Silva", Papel.FAMILIAR, maria);
        Jogo xadrez = f.jogos.adicionar("Xadrez");
        RequisicaoJogoResposta r = f.jogos.requisitar(joao, maria, null, "xadrez");
        assertEquals(ResultadoRequisicao.RESERVADO, r.resultado());
        assertEquals(EstadoJogo.EM_USO, xadrez.getEstado());
        assertThrows(EstadoInvalidoException.class, () -> f.jogos.requisitar(joao, maria, xadrez.getId(), null));
        f.jogos.devolver(joao, xadrez.getId());
        assertEquals(EstadoJogo.DISPONIVEL, xadrez.getEstado());

        assertEquals(ResultadoRequisicao.NAO_EXISTE, f.jogos.requisitar(joao, maria, null, "Scrabble").resultado());
        var d = f.jogos.pedirAdicao(joao, maria, "Scrabble");
        assertEquals(1, f.notificacoes.listar(Destinatario.ADMINISTRACAO, null).size());
        f.jogos.adicionar("scrabble");
        assertEquals(EstadoDesejo.ADICIONADO, d.getEstado());
    }
}
