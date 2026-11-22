package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoFogao;
import pt.unl.fct.msp.elderlyhealth.model.MotivoCorteFogao;
import pt.unl.fct.msp.elderlyhealth.model.OcorrenciaFogao;

class FogaoServiceTest {
    @Test
    void semUtensilioDesligaLogo() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        OcorrenciaFogao o = f.fogao.ligado(id, false);
        assertEquals(EstadoFogao.AGUARDA_SEGURANCA, o.getEstado());
        assertEquals(MotivoCorteFogao.SEM_UTENSILIO, o.getMotivo());
        assertEquals(1, f.notificacoes.listar(Destinatario.SEGURANCA, id).size());
        f.fogao.estabilizar(o.getId(), "Carlos", "Sem perigo");
        assertEquals(EstadoFogao.ESTABILIZADO, o.getEstado());
    }

    @Test
    void desligaAoFimDoTempoOuPeloUtilizador() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        OcorrenciaFogao o = f.fogao.ligado(id, true);
        assertThrows(EstadoInvalidoException.class, () -> f.fogao.ligado(id, true));
        f.clock.avancar(Duration.ofMinutes(31));
        f.fogao.verificarTempo();
        assertEquals(EstadoFogao.AGUARDA_SEGURANCA, o.getEstado());
        assertEquals(MotivoCorteFogao.TEMPO_EXCEDIDO, o.getMotivo());
        OcorrenciaFogao o2 = f.fogao.ligado(id, true);
        f.fogao.desligadoPeloUtilizador(o2.getId());
        assertEquals(EstadoFogao.DESLIGADO_PELO_UTILIZADOR, o2.getEstado());
    }
}
