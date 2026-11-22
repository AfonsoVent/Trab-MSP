package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;

class TurnoServiceTest {
    @Test
    void validaEPropoeTurnos() {
        Fixtures f = new Fixtures();
        Utilizador rita = f.conta("Rita Gomes", Papel.ENFERMEIRO);
        Utilizador admin = f.conta("Admin Clinica", Papel.ADMIN);
        Utilizador joao = f.conta("Joao Silva", Papel.FAMILIAR);
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 26, 8, 0);
        f.turnos.propor(rita.getId(), inicio, inicio.plusHours(8), "Piso 2");
        assertEquals(1, f.turnos.listar(rita).size());
        assertEquals(1, f.turnos.listar(admin).size());
        assertThrows(PedidoInvalidoException.class, () -> f.turnos.propor(rita.getId(), inicio.plusHours(4), inicio.plusHours(10), null));
        assertThrows(PedidoInvalidoException.class, () -> f.turnos.propor(rita.getId(), inicio.plusDays(1), inicio.plusDays(1).plusHours(14), null));
        assertThrows(PedidoInvalidoException.class, () -> f.turnos.propor(rita.getId(), inicio.minusDays(2), inicio.minusDays(2).plusHours(8), null));
        assertThrows(PedidoInvalidoException.class, () -> f.turnos.propor(joao.getId(), inicio, inicio.plusHours(8), null));
    }
}
