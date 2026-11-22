package pt.unl.fct.msp.elderlyhealth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.model.CategoriaDocumento;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoAlta;
import pt.unl.fct.msp.elderlyhealth.model.EstadoIdoso;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.ProcessoAlta;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;

class AltaServiceTest {
    @Test
    void fluxoCompletoAteArquivar() {
        Fixtures f = new Fixtures();
        Idoso maria = f.criarIdoso();
        Utilizador enf = f.conta("Rita Gomes", Papel.ENFERMEIRO);
        Utilizador admin = f.conta("Admin Clinica", Papel.ADMIN);
        ProcessoAlta p = f.altas.iniciar(enf, maria.getId(), "Recuperada", "Losartan 50 mg", "Caminhar 20 min/dia");
        assertEquals(EstadoAlta.AGUARDA_ADMINISTRACAO, p.getEstado());
        assertEquals(1, f.notificacoes.listar(Destinatario.ADMINISTRACAO, maria.getId()).size());
        f.altas.validar(admin, p.getId(), "");
        assertEquals(EstadoAlta.AGUARDA_ATIVIDADES_PRE_ALTA, p.getEstado());
        assertEquals(EstadoIdoso.ALTA, maria.getEstado());
        f.altas.confirmarPreAlta(enf, p.getId());
        assertEquals(EstadoAlta.AGUARDA_ASSINATURA, p.getEstado());
        f.altas.assinar(enf, p.getId());
        assertEquals(EstadoAlta.CONCLUIDA, p.getEstado());
        assertEquals(EstadoIdoso.ARQUIVADO, maria.getEstado());
        assertFalse(maria.isAtivo());
        assertTrue(f.documentos.lerTexto(maria.getId(), CategoriaDocumento.RELATORIOS, p.getDocumento()).contains("Assinado por: Rita Gomes"));
        assertTrue(f.notificacoes.listar(Destinatario.IDOSO, maria.getId()).get(0).getMensagem().contains("Losartan"));
        assertThrows(EstadoInvalidoException.class, () -> f.quedas.registarQueda(maria.getId(), null));
    }

    @Test
    void pendenciasSuspendemAAlta() {
        Fixtures f = new Fixtures();
        Idoso maria = f.criarIdoso();
        Utilizador enf = f.conta("Rita Gomes", Papel.ENFERMEIRO);
        Utilizador admin = f.conta("Admin Clinica", Papel.ADMIN);
        f.tensao.registarMedicao(maria.getId(), null, 190, 125, null);
        ProcessoAlta p = f.altas.iniciar(enf, maria.getId(), "Pronta", "", "");
        assertEquals(1, p.getPendenciasClinicas().size());
        f.altas.validar(admin, p.getId(), "");
        assertEquals(EstadoAlta.SUSPENSA, p.getEstado());
        assertEquals(EstadoIdoso.INTERNADO, maria.getEstado());
        ProcessoAlta p2 = f.altas.iniciar(enf, maria.getId(), "Pronta", "", "");
        f.tensao.prestarApoio(f.tensao.aguardamApoio().get(0).getId(), "Rita", "ok");
        f.altas.validar(admin, p2.getId(), "Fatura de outubro por liquidar");
        assertEquals(EstadoAlta.SUSPENSA, p2.getEstado());
    }
}
