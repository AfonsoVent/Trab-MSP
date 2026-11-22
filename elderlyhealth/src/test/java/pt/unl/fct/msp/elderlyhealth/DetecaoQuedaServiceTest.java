package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.AlertaQueda;
import pt.unl.fct.msp.elderlyhealth.model.CategoriaDocumento;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoQueda;
import pt.unl.fct.msp.elderlyhealth.model.Parametros;

class DetecaoQuedaServiceTest {
    @Test
    void idosoDizQueEstaBemCancelaAlerta() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        AlertaQueda a = f.quedas.registarQueda(id, "wearable-7");
        assertEquals(EstadoQueda.AGUARDA_RESPOSTA_IDOSO, a.getEstado());
        f.quedas.responder(a.getId(), false);
        assertEquals(EstadoQueda.DESCARTADO, a.getEstado());
        assertTrue(f.notificacoes.listar(Destinatario.ENFERMEIRO, id).isEmpty());
    }

    @Test
    void idosoPedeAjudaAlertaEnfermeiro() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        AlertaQueda a = f.quedas.registarQueda(id, "wearable-7");
        f.quedas.responder(a.getId(), true);
        assertEquals(EstadoQueda.INCIDENTE_REGISTADO, a.getEstado());
        assertFalse(a.isEscaladoPorTimeout());
        assertEquals("Q204", a.getQuarto());
        assertEquals(1, f.notificacoes.listar(Destinatario.ENFERMEIRO, id).size());
    }

    @Test
    void semRespostaEm1MinutoEscalaEDepoisRegistaIncidente() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        AlertaQueda a = f.quedas.registarQueda(id, "wearable-7");
        f.clock.avancar(Duration.ofSeconds(61));
        f.quedas.escalarSemResposta();
        assertEquals(EstadoQueda.INCIDENTE_REGISTADO, a.getEstado());
        assertTrue(a.isEscaladoPorTimeout());
        assertThrows(EstadoInvalidoException.class, () -> f.quedas.responder(a.getId(), false));
        assertEquals("incidente-queda-" + a.getId() + ".txt",
                f.documentos.listar(id, CategoriaDocumento.RELATORIOS).get(0).nome());
        f.quedas.atender(a.getId(), "Enf. Rita", "Idoso no chão, sem ferimentos. Levantado e observado.");
        assertEquals(EstadoQueda.ATENDIDO, a.getEstado());
        assertTrue(f.documentos.lerTexto(id, CategoriaDocumento.RELATORIOS, a.getDocumento()).contains("sem ferimentos"));
        assertEquals(0, f.quedas.ativas(id));
    }

    @Test
    void tempoDeRespostaConfiguravel() {
        Fixtures f = new Fixtures();
        Parametros p = f.parametros.obter();
        p.setRespostaQuedaSegundos(30);
        f.parametros.atualizar(p);
        Long id = f.criarIdoso().getId();
        AlertaQueda a = f.quedas.registarQueda(id, null);
        f.clock.avancar(Duration.ofSeconds(31));
        f.quedas.escalarSemResposta();
        assertEquals(EstadoQueda.INCIDENTE_REGISTADO, a.getEstado());
    }

    @Test
    void relatorioAntesDoAlertaDaConflito() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        AlertaQueda a = f.quedas.registarQueda(id, null);
        assertThrows(EstadoInvalidoException.class, () -> f.quedas.atender(a.getId(), "Enf. Rita", "x"));
    }
}
