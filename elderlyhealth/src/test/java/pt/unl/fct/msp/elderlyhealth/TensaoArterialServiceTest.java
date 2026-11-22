package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.CategoriaDocumento;
import pt.unl.fct.msp.elderlyhealth.model.EstadoApoioTensao;
import pt.unl.fct.msp.elderlyhealth.model.Parametros;
import pt.unl.fct.msp.elderlyhealth.model.ClassificacaoTensao;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.MedicaoTensao;

class TensaoArterialServiceTest {
    @Test
    void classificacao() {
        Fixtures f = new Fixtures();
        assertEquals(ClassificacaoTensao.NORMAL, f.tensao.classificar(120, 80));
        assertEquals(ClassificacaoTensao.ALERTA_NAO_GRAVE, f.tensao.classificar(150, 95));
        assertEquals(ClassificacaoTensao.ALERTA_NAO_GRAVE, f.tensao.classificar(85, 55));
        assertEquals(ClassificacaoTensao.ALERTA_GRAVE, f.tensao.classificar(185, 100));
        assertEquals(ClassificacaoTensao.ALERTA_GRAVE, f.tensao.classificar(170, 125));
        assertEquals(ClassificacaoTensao.ALERTA_GRAVE, f.tensao.classificar(75, 50));
    }

    @Test
    void normalNotificaApenasIdoso() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        MedicaoTensao m = f.tensao.registarMedicao(id, "tensiometro-1", 120, 80, 70);
        assertEquals(ClassificacaoTensao.NORMAL, m.getClassificacao());
        assertEquals(1, f.notificacoes.listar(Destinatario.IDOSO, id).size());
        assertTrue(f.notificacoes.listar(Destinatario.ENFERMEIRO, id).isEmpty());
    }

    @Test
    void naoGraveGeraRelatorioDeCuidados() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        MedicaoTensao m = f.tensao.registarMedicao(id, null, 150, 95, null);
        assertEquals(ClassificacaoTensao.ALERTA_NAO_GRAVE, m.getClassificacao());
        assertTrue(!m.getRecomendacoes().isEmpty());
    }

    @Test
    void graveAlertaEnfermeiro() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        MedicaoTensao m = f.tensao.registarMedicao(id, null, 190, 125, 110);
        assertEquals(1, f.notificacoes.listar(Destinatario.ENFERMEIRO, id).size());
        assertEquals(1, f.tensao.historico(id).size());
        assertEquals(EstadoApoioTensao.AGUARDA_APOIO, m.getEstadoApoio());
        assertEquals(1, f.tensao.aguardamApoio().size());
        f.tensao.prestarApoio(m.getId(), "Enf. Rita", "Medicação administrada, repouso");
        assertEquals(EstadoApoioTensao.APOIO_PRESTADO, m.getEstadoApoio());
        assertTrue(f.tensao.aguardamApoio().isEmpty());
        assertTrue(f.documentos.lerTexto(id, CategoriaDocumento.RELATORIOS, "relatorio-cuidados-tensao-" + m.getId() + ".txt")
                .contains("Medicação administrada"));
        assertThrows(EstadoInvalidoException.class, () -> f.tensao.prestarApoio(m.getId(), "Enf. Rita", "x"));
    }

    @Test
    void limitesConfiguraveisPelaAdministracao() {
        Fixtures f = new Fixtures();
        Parametros p = f.parametros.obter();
        p.setTensaoSistolicaAlta(130);
        f.parametros.atualizar(p);
        assertEquals(ClassificacaoTensao.ALERTA_NAO_GRAVE, f.tensao.classificar(135, 80));
        Parametros errado = f.parametros.obter();
        errado.setTensaoSistolicaAlta(200);
        assertThrows(PedidoInvalidoException.class, () -> f.parametros.atualizar(errado));
    }

    @Test
    void sistolicaMenorQueDiastolicaEInvalida() {
        Fixtures f = new Fixtures();
        Long id = f.criarIdoso().getId();
        assertThrows(PedidoInvalidoException.class, () -> f.tensao.registarMedicao(id, null, 80, 90, null));
    }
}
