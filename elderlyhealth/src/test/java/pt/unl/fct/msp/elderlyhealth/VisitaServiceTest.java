package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.exception.AcessoNegadoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoVisita;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.model.Visita;

class VisitaServiceTest {
    private static final LocalDateTime AMANHA_15H = LocalDateTime.of(2026, 10, 26, 15, 0);

    @Test
    void familiarMarcaVisitaENotificaEnfermeiro() {
        Fixtures f = new Fixtures();
        Long maria = f.criarIdoso().getId();
        Utilizador joao = f.conta("Joao Silva", Papel.FAMILIAR, maria);
        Visita v = f.visitas.marcar(joao, maria, AMANHA_15H, 60, "João e Ana");
        assertEquals(EstadoVisita.MARCADA, v.getEstado());
        assertEquals(AMANHA_15H.plusHours(1), v.getFim());
        assertEquals(1, f.notificacoes.listar(Destinatario.ENFERMEIRO, maria).size());
        assertEquals(1, f.visitas.listar(joao).size());
    }

    @Test
    void soAFamiliaDoIdosoPodeMarcar() {
        Fixtures f = new Fixtures();
        Long maria = f.criarIdoso().getId();
        Utilizador estranho = f.conta("Outro Familiar", Papel.FAMILIAR);
        Utilizador enf = f.conta("Rita Gomes", Papel.ENFERMEIRO);
        assertThrows(AcessoNegadoException.class, () -> f.visitas.marcar(estranho, maria, AMANHA_15H, 60, null));
        assertThrows(AcessoNegadoException.class, () -> f.visitas.marcar(enf, maria, AMANHA_15H, 60, null));
    }

    @Test
    void validaHorarioAntecedenciaESobreposicao() {
        Fixtures f = new Fixtures();
        Long maria = f.criarIdoso().getId();
        Utilizador joao = f.conta("Joao Silva", Papel.FAMILIAR, maria);
        assertThrows(PedidoInvalidoException.class, () -> f.visitas.marcar(joao, maria, LocalDateTime.of(2026, 10, 25, 9, 0), 60, null));
        assertThrows(PedidoInvalidoException.class, () -> f.visitas.marcar(joao, maria, LocalDateTime.of(2026, 10, 25, 11, 0), 60, null));
        assertThrows(PedidoInvalidoException.class, () -> f.visitas.marcar(joao, maria, AMANHA_15H.withHour(8), 60, null));
        assertThrows(PedidoInvalidoException.class, () -> f.visitas.marcar(joao, maria, AMANHA_15H.withHour(19), 90, null));
        assertThrows(PedidoInvalidoException.class, () -> f.visitas.marcar(joao, maria, AMANHA_15H, 300, null));
        assertThrows(PedidoInvalidoException.class, () -> f.visitas.marcar(joao, maria, AMANHA_15H.plusDays(60), 60, null));
        f.visitas.marcar(joao, maria, AMANHA_15H, 60, null);
        assertThrows(PedidoInvalidoException.class, () -> f.visitas.marcar(joao, maria, AMANHA_15H.plusMinutes(30), 60, null));
        assertTrue(f.notificacoes.listar(Destinatario.FAMILIA, maria).stream()
                .anyMatch(n -> n.getMensagem().startsWith("Não foi possível")));
        Visita v = f.visitas.marcar(joao, maria, AMANHA_15H.plusHours(1), 60, null);
        f.visitas.cancelar(joao, v.getId());
        assertEquals(EstadoVisita.CANCELADA, v.getEstado());
    }
}
