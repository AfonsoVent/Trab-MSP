package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoManutencao;
import pt.unl.fct.msp.elderlyhealth.model.EstadoRefeicao;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.PedidoManutencao;
import pt.unl.fct.msp.elderlyhealth.model.PedidoRefeicao;
import pt.unl.fct.msp.elderlyhealth.model.PrioridadeManutencao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;

class PedidosServiceTest {
    @Test
    void refeicaoEspecialValidadaEAprovada() {
        Fixtures f = new Fixtures();
        Long maria = f.criarIdoso().getId();
        Utilizador joao = f.conta("Joao Silva", Papel.FAMILIAR, maria);
        Utilizador enf = f.conta("Rita Gomes", Papel.ENFERMEIRO);
        LocalDate amanha = LocalDate.of(2026, 10, 26);
        assertThrows(PedidoInvalidoException.class, () -> f.refeicoes.pedir(joao, maria, List.of(), "", "", List.of("ALMOCO"), amanha, amanha));
        assertThrows(PedidoInvalidoException.class, () -> f.refeicoes.pedir(joao, maria, List.of("SEM_SAL"), "", "", List.of(), amanha, amanha));
        assertThrows(PedidoInvalidoException.class, () -> f.refeicoes.pedir(joao, maria, List.of("SEM_SAL"), "", "", List.of("ALMOCO"), amanha, amanha.minusDays(3)));
        PedidoRefeicao p = f.refeicoes.pedir(joao, maria, List.of("SEM_SAL"), "Marisco", "", List.of("ALMOCO", "JANTAR"), amanha, amanha.plusDays(7));
        assertEquals(1, f.notificacoes.listar(Destinatario.ENFERMEIRO, maria).size());
        assertThrows(PedidoInvalidoException.class, () -> f.refeicoes.decidir(enf, p.getId(), false, ""));
        f.refeicoes.decidir(enf, p.getId(), true, null);
        assertEquals(EstadoRefeicao.APROVADO, p.getEstado());
        assertThrows(EstadoInvalidoException.class, () -> f.refeicoes.decidir(enf, p.getId(), false, "x"));
    }

    @Test
    void manutencaoResolvidaOuInvalida() {
        Fixtures f = new Fixtures();
        Utilizador enf = f.conta("Rita Gomes", Papel.ENFERMEIRO);
        Utilizador tec = f.conta("Paulo Santos", Papel.TECNICO);
        PedidoManutencao p = f.manutencao.criar(enf, "Q112", "Lâmpada fundida", PrioridadeManutencao.ALTA);
        assertEquals(1, f.notificacoes.listar(Destinatario.TECNICO, null).size());
        assertEquals(1, f.manutencao.listar(tec).size());
        f.manutencao.tratar(tec, p.getId(), true, "Substituída");
        assertEquals(EstadoManutencao.RESOLVIDO, p.getEstado());
        PedidoManutencao p2 = f.manutencao.criar(enf, "Q113", "Torneira a pingar", null);
        assertThrows(PedidoInvalidoException.class, () -> f.manutencao.tratar(tec, p2.getId(), false, " "));
        f.manutencao.tratar(tec, p2.getId(), false, "Já foi reparada ontem");
        assertEquals(EstadoManutencao.INVALIDO, p2.getEstado());
        assertTrue(f.notificacoes.todas().stream().anyMatch(n -> enf.getId().equals(n.getUtilizadorId())));
    }

    @Test
    void monitorizacaoSoCorreNoHorarioEComSimulacao() {
        Fixtures f = new Fixtures();
        f.criarIdoso();
        assertEquals(0, f.monitorizacao.executar());
        var p = f.parametros.obter();
        p.setSimularDispositivos(true);
        f.parametros.atualizar(p);
        assertEquals(1, f.monitorizacao.executar());
        assertEquals(0, f.monitorizacao.executar());
        f.clock.avancar(java.time.Duration.ofMinutes(21));
        assertEquals(1, f.monitorizacao.executar());
        f.clock.avancar(java.time.Duration.ofHours(11));
        assertEquals(0, f.monitorizacao.executar());
    }
}
