package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.dto.InscricaoMissaResposta;
import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Missa;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;

class MissaServiceTest {
    @Test
    void inscricaoComConvidadosRespeitaAsVagas() {
        Fixtures f = new Fixtures();
        Long maria = f.criarIdoso().getId();
        Long manuel = f.criarIdoso("Manuel Ferreira", "256789010", "Q112").getId();
        Utilizador joao = f.conta("Joao Silva", Papel.FAMILIAR, maria, manuel);
        Missa m = f.missas.criar(LocalDateTime.of(2026, 11, 1, 11, 0), "Capela", "Padre António", 4);
        InscricaoMissaResposta r = f.missas.inscrever(joao, m.getId(), maria);
        assertTrue(r.perguntarConvidados());
        assertEquals(3, r.vagasRestantes());
        assertThrows(EstadoInvalidoException.class, () -> f.missas.convidados(joao, r.inscricao().getId(), 4));
        f.missas.convidados(joao, r.inscricao().getId(), 2);
        assertEquals(1, f.missas.vagas(m));
        InscricaoMissaResposta ultima = f.missas.inscrever(joao, m.getId(), manuel);
        assertFalse(ultima.perguntarConvidados());
        assertEquals(0, f.missas.vagas(m));
    }

    @Test
    void semVagasDaErro() {
        Fixtures f = new Fixtures();
        Long maria = f.criarIdoso().getId();
        Long manuel = f.criarIdoso("Manuel Ferreira", "256789010", "Q112").getId();
        Utilizador joao = f.conta("Joao Silva", Papel.FAMILIAR, maria, manuel);
        Missa m = f.missas.criar(LocalDateTime.of(2026, 11, 1, 11, 0), "Capela", "", 1);
        f.missas.inscrever(joao, m.getId(), maria);
        assertThrows(EstadoInvalidoException.class, () -> f.missas.inscrever(joao, m.getId(), maria));
        assertThrows(EstadoInvalidoException.class, () -> f.missas.inscrever(joao, m.getId(), manuel));
        assertEquals(1, f.missas.planeadas(joao).get(0).inscricoes().size());
    }
}
