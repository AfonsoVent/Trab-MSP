package pt.unl.fct.msp.elderlyhealth.service;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import pt.unl.fct.msp.elderlyhealth.exception.EstadoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.PedidoInvalidoException;
import pt.unl.fct.msp.elderlyhealth.exception.RecursoNaoEncontradoException;
import pt.unl.fct.msp.elderlyhealth.model.CategoriaDocumento;
import pt.unl.fct.msp.elderlyhealth.model.Destinatario;
import pt.unl.fct.msp.elderlyhealth.model.EstadoAlta;
import pt.unl.fct.msp.elderlyhealth.model.EstadoIdoso;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.ProcessoAlta;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.ProcessoAltaRepository;

@Service
public class AltaService {
    private final ProcessoAltaRepository processos;
    private final IdosoService idosos;
    private final DetecaoQuedaService quedas;
    private final TensaoArterialService tensao;
    private final RefeicaoService refeicoes;
    private final DocumentoService documentos;
    private final NotificacaoService notificacoes;
    private final Clock clock;

    public AltaService(ProcessoAltaRepository processos, IdosoService idosos, DetecaoQuedaService quedas,
                       TensaoArterialService tensao, RefeicaoService refeicoes, DocumentoService documentos,
                       NotificacaoService notificacoes, Clock clock) {
        this.processos = processos;
        this.idosos = idosos;
        this.quedas = quedas;
        this.tensao = tensao;
        this.refeicoes = refeicoes;
        this.documentos = documentos;
        this.notificacoes = notificacoes;
        this.clock = clock;
    }

    public synchronized ProcessoAlta iniciar(Utilizador enfermeiro, Long idosoId, String notaClinica,
                                             String receitas, String recomendacoes) {
        Idoso idoso = idosos.obterAtivo(idosoId);
        if (idoso.getEstado() != EstadoIdoso.INTERNADO) {
            throw new EstadoInvalidoException(idoso.getNome() + " não está internado(a)");
        }
        boolean aberto = processos.todos().stream().anyMatch(p -> p.getIdosoId().equals(idosoId)
                && p.getEstado() != EstadoAlta.SUSPENSA && p.getEstado() != EstadoAlta.CONCLUIDA);
        if (aberto) {
            throw new EstadoInvalidoException("Já existe um processo de alta em curso para " + idoso.getNome());
        }
        if (notaClinica == null || notaClinica.isBlank()) {
            throw new PedidoInvalidoException("Escreva a nota clínica da alta");
        }
        ProcessoAlta p = new ProcessoAlta();
        p.setIdosoId(idosoId);
        p.setIniciadoPor(enfermeiro.getNome());
        p.setNotaClinica(notaClinica.trim());
        p.setReceitas(receitas == null ? "" : receitas.trim());
        p.setRecomendacoes(recomendacoes == null ? "" : recomendacoes.trim());
        p.setPendenciasClinicas(pendenciasClinicas(idosoId));
        p.setEstado(EstadoAlta.AGUARDA_ADMINISTRACAO);
        p.setIniciadoEm(clock.instant());
        p.setAtualizadoEm(p.getIniciadoEm());
        processos.guardar(p);
        notificacoes.enviar(Destinatario.ADMINISTRACAO, idosoId, ref(p),
                "Pedido de validação da alta de " + idoso.getNome() + " (iniciado por " + enfermeiro.getNome() + ")"
                        + (p.getPendenciasClinicas().isEmpty() ? "" : ". Pendências clínicas: " + String.join("; ", p.getPendenciasClinicas())));
        return p;
    }

    public synchronized ProcessoAlta validar(Utilizador admin, Long id, String pendenciasAdministrativas) {
        ProcessoAlta p = noEstado(id, EstadoAlta.AGUARDA_ADMINISTRACAO);
        Idoso idoso = idosos.obter(p.getIdosoId());
        p.setPendenciasClinicas(pendenciasClinicas(p.getIdosoId()));
        p.setPendenciasAdministrativas(pendenciasAdministrativas == null ? "" : pendenciasAdministrativas.trim());
        p.setValidadoPor(admin.getNome());
        tocar(p);
        List<String> todas = new ArrayList<>(p.getPendenciasClinicas());
        if (!p.getPendenciasAdministrativas().isEmpty()) {
            todas.add(p.getPendenciasAdministrativas());
        }
        if (!todas.isEmpty()) {
            p.setEstado(EstadoAlta.SUSPENSA);
            tocar(p);
            notificacoes.enviar(Destinatario.ENFERMEIRO, p.getIdosoId(), ref(p),
                    "Alta de " + idoso.getNome() + " suspensa. Pendências: " + String.join("; ", todas));
            return p;
        }
        idoso.setEstado(EstadoIdoso.ALTA);
        idosos.guardar(idoso);
        p.setEstado(EstadoAlta.AGUARDA_ATIVIDADES_PRE_ALTA);
        tocar(p);
        notificacoes.enviar(Destinatario.ENFERMEIRO, p.getIdosoId(), ref(p),
                "A administração validou a alta de " + idoso.getNome() + ". Realize as atividades pré-alta e confirme na aplicação.");
        return p;
    }

    public synchronized ProcessoAlta confirmarPreAlta(Utilizador enfermeiro, Long id) {
        ProcessoAlta p = noEstado(id, EstadoAlta.AGUARDA_ATIVIDADES_PRE_ALTA);
        p.setEstado(EstadoAlta.AGUARDA_ASSINATURA);
        p.setDocumento(documentos.guardarTexto(p.getIdosoId(), CategoriaDocumento.RELATORIOS,
                "documento-alta-" + p.getId() + ".txt", texto(p)).nome());
        tocar(p);
        notificacoes.enviar(Destinatario.ENFERMEIRO, p.getIdosoId(), ref(p),
                "O documento de alta está pronto para ser assinado (confirmado por " + enfermeiro.getNome() + ")");
        return p;
    }

    public synchronized ProcessoAlta assinar(Utilizador enfermeiro, Long id) {
        ProcessoAlta p = noEstado(id, EstadoAlta.AGUARDA_ASSINATURA);
        Idoso idoso = idosos.obter(p.getIdosoId());
        p.setAssinadoPor(enfermeiro.getNome());
        p.setConcluidoEm(clock.instant());
        p.setEstado(EstadoAlta.CONCLUIDA);
        documentos.substituirTexto(p.getIdosoId(), CategoriaDocumento.RELATORIOS, p.getDocumento(), texto(p));
        String receitas = p.getReceitas().isEmpty() ? "sem receitas" : p.getReceitas();
        String recomendacoes = p.getRecomendacoes().isEmpty() ? "sem recomendações" : p.getRecomendacoes();
        notificacoes.enviar(Destinatario.IDOSO, p.getIdosoId(), ref(p),
                "Alta concluída. Receitas: " + receitas + ". Recomendações: " + recomendacoes);
        notificacoes.enviar(Destinatario.FAMILIA, p.getIdosoId(), ref(p),
                idoso.getNome() + " teve alta. Receitas: " + receitas + ". Recomendações: " + recomendacoes);
        idoso.setEstado(EstadoIdoso.ARQUIVADO);
        idoso.setAltaEm(clock.instant());
        idosos.guardar(idoso);
        tocar(p);
        return p;
    }

    public List<String> pendenciasClinicas(Long idosoId) {
        List<String> r = new ArrayList<>();
        long q = quedas.ativas(idosoId);
        if (q > 0) {
            r.add(q + " incidente(s) de queda por atender");
        }
        long t = tensao.aguardamApoio().stream().filter(m -> m.getIdosoId().equals(idosoId)).count();
        if (t > 0) {
            r.add(t + " alerta(s) grave(s) de tensão sem apoio registado");
        }
        long ref = refeicoes.pendentes(idosoId);
        if (ref > 0) {
            r.add(ref + " pedido(s) de refeição especial por decidir");
        }
        return r;
    }

    public List<ProcessoAlta> listar() {
        return processos.todos().stream().sorted(Comparator.comparing(ProcessoAlta::getAtualizadoEm).reversed()).toList();
    }

    public ProcessoAlta obter(Long id) {
        return processos.procurar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Processo de alta " + id + " não existe"));
    }

    private ProcessoAlta noEstado(Long id, EstadoAlta esperado) {
        ProcessoAlta p = obter(id);
        if (p.getEstado() != esperado) {
            throw new EstadoInvalidoException("O processo de alta está em " + p.getEstado() + " (esperado " + esperado + ")");
        }
        return p;
    }

    private String texto(ProcessoAlta p) {
        Idoso idoso = idosos.obter(p.getIdosoId());
        return "DOCUMENTO DE ALTA #" + p.getId() + "\n\n"
                + "Idoso: " + idoso.getNome() + " (NIF " + idoso.getNif() + ")\n"
                + "Quarto: " + idoso.getQuarto() + "\n"
                + "Internado desde: " + (idoso.getRegistadoEm() == null ? "-" : Tempo.DATA_HORA.format(idoso.getRegistadoEm())) + "\n"
                + "Processo iniciado por: " + p.getIniciadoPor() + " em " + Tempo.DATA_HORA.format(p.getIniciadoEm()) + "\n"
                + "Validado pela administração: " + p.getValidadoPor() + "\n\n"
                + "Nota clínica:\n" + p.getNotaClinica() + "\n\n"
                + "Receitas:\n" + (p.getReceitas().isEmpty() ? "-" : p.getReceitas()) + "\n\n"
                + "Recomendações:\n" + (p.getRecomendacoes().isEmpty() ? "-" : p.getRecomendacoes()) + "\n\n"
                + (p.getAssinadoPor() == null ? "Por assinar\n"
                : "Assinado por: " + p.getAssinadoPor() + " em " + Tempo.DATA_HORA.format(p.getConcluidoEm()) + "\n");
    }

    private void tocar(ProcessoAlta p) {
        p.setAtualizadoEm(clock.instant());
        processos.guardar(p);
    }

    private static String ref(ProcessoAlta p) {
        return "ALTA#" + p.getId();
    }
}
