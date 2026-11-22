package pt.unl.fct.msp.elderlyhealth;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;

import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.AlertaQuedaRepository;
import pt.unl.fct.msp.elderlyhealth.repository.ContactoFamiliarRepository;
import pt.unl.fct.msp.elderlyhealth.repository.DesejoJogoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.IdosoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.InscricaoMissaRepository;
import pt.unl.fct.msp.elderlyhealth.repository.JogoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.MedicaoTensaoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.MissaRepository;
import pt.unl.fct.msp.elderlyhealth.repository.NotificacaoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.OcorrenciaFogaoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.PedidoContactoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.PedidoManutencaoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.PedidoRefeicaoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.PedidoRegistoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.ProcessoAltaRepository;
import pt.unl.fct.msp.elderlyhealth.repository.TurnoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.UtilizadorRepository;
import pt.unl.fct.msp.elderlyhealth.repository.VisitaRepository;
import pt.unl.fct.msp.elderlyhealth.service.AltaService;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.CifraService;
import pt.unl.fct.msp.elderlyhealth.service.ContactoFamiliarService;
import pt.unl.fct.msp.elderlyhealth.service.DetecaoQuedaService;
import pt.unl.fct.msp.elderlyhealth.service.DocumentoService;
import pt.unl.fct.msp.elderlyhealth.service.FogaoService;
import pt.unl.fct.msp.elderlyhealth.service.IdosoService;
import pt.unl.fct.msp.elderlyhealth.service.JogoService;
import pt.unl.fct.msp.elderlyhealth.service.ManutencaoService;
import pt.unl.fct.msp.elderlyhealth.service.MissaService;
import pt.unl.fct.msp.elderlyhealth.service.MonitorizacaoService;
import pt.unl.fct.msp.elderlyhealth.service.NotificacaoService;
import pt.unl.fct.msp.elderlyhealth.service.ParametrosService;
import pt.unl.fct.msp.elderlyhealth.service.RefeicaoService;
import pt.unl.fct.msp.elderlyhealth.service.RegistoContaService;
import pt.unl.fct.msp.elderlyhealth.service.TensaoArterialService;
import pt.unl.fct.msp.elderlyhealth.service.TurnoService;
import pt.unl.fct.msp.elderlyhealth.service.VisitaService;

public class Fixtures {
    public final MutableClock clock = new MutableClock();
    public final ParametrosService parametros = new ParametrosService();
    public final IdosoRepository idosoRepo = new IdosoRepository();
    public final NotificacaoService notificacoes = new NotificacaoService(new NotificacaoRepository(), clock);
    public final IdosoService idosos = new IdosoService(idosoRepo);
    public final UtilizadorRepository utilizadorRepo = new UtilizadorRepository();
    public final ContactoFamiliarRepository contactoRepo = new ContactoFamiliarRepository();
    public final AuthService auth = new AuthService(utilizadorRepo, contactoRepo, clock, Duration.ofHours(8));
    public final Path pastaStorage = tempDir();
    public final CifraService cifra = new CifraService("", pastaStorage.toString());
    public final DocumentoService documentos = new DocumentoService(idosos, cifra, pastaStorage.toString());
    public final RegistoContaService registos = new RegistoContaService(new PedidoRegistoRepository(), idosoRepo,
            utilizadorRepo, documentos, notificacoes, parametros, clock);
    public final ContactoFamiliarService contactos = new ContactoFamiliarService(new PedidoContactoRepository(),
            contactoRepo, idosos, notificacoes, parametros, auth, clock);
    public final DetecaoQuedaService quedas = new DetecaoQuedaService(new AlertaQuedaRepository(), idosos,
            notificacoes, documentos, parametros, clock);
    public final TensaoArterialService tensao = new TensaoArterialService(new MedicaoTensaoRepository(), idosos,
            notificacoes, documentos, parametros, clock);
    public final VisitaService visitas = new VisitaService(new VisitaRepository(), contactoRepo, idosos,
            notificacoes, parametros, clock);
    public final MissaService missas = new MissaService(new MissaRepository(), new InscricaoMissaRepository(), idosos,
            notificacoes, clock);
    public final JogoService jogos = new JogoService(new JogoRepository(), new DesejoJogoRepository(), idosos,
            notificacoes, clock);
    public final ManutencaoService manutencao = new ManutencaoService(new PedidoManutencaoRepository(), notificacoes, clock);
    public final RefeicaoService refeicoes = new RefeicaoService(new PedidoRefeicaoRepository(), idosos, notificacoes, clock);
    public final AltaService altas = new AltaService(new ProcessoAltaRepository(), idosos, quedas, tensao, refeicoes,
            documentos, notificacoes, clock);
    public final TurnoService turnos = new TurnoService(new TurnoRepository(), auth, notificacoes, parametros, clock);
    public final FogaoService fogao = new FogaoService(new OcorrenciaFogaoRepository(), idosos, notificacoes, parametros, clock);
    public final MonitorizacaoService monitorizacao = new MonitorizacaoService(idosos, tensao, parametros, clock);

    private static Path tempDir() {
        try {
            Path p = Files.createTempDirectory("elderlyhealth-test");
            p.toFile().deleteOnExit();
            return p;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Idoso criarIdoso() {
        return criarIdoso("Maria Silva", "234567899", "Q204");
    }

    public Idoso criarIdoso(String nome, String nif, String quarto) {
        Idoso i = new Idoso();
        i.setNome(nome);
        i.setNif(nif);
        i.setDataNascimento(LocalDate.of(1942, 5, 17));
        i.setInformacaoMedica("Hipertensão");
        i.setQuarto(quarto);
        i.setRegistadoEm(clock.instant());
        return idosoRepo.guardar(i);
    }

    public Utilizador conta(String nome, Papel papel, Long... idosoIds) {
        Utilizador u = auth.criarConta(nome, nome.toLowerCase().replace(' ', '.') + "@mail.pt", "teste1234", papel);
        for (Long id : idosoIds) {
            u.getIdosoIds().add(id);
        }
        return utilizadorRepo.guardar(u);
    }
}
