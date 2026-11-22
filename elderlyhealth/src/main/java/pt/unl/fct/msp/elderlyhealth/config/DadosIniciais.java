package pt.unl.fct.msp.elderlyhealth.config;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import pt.unl.fct.msp.elderlyhealth.model.CategoriaDocumento;
import pt.unl.fct.msp.elderlyhealth.model.ContactoEmergencia;
import pt.unl.fct.msp.elderlyhealth.model.ContactoFamiliar;
import pt.unl.fct.msp.elderlyhealth.model.EstadoJogo;
import pt.unl.fct.msp.elderlyhealth.model.Idoso;
import pt.unl.fct.msp.elderlyhealth.model.Jogo;
import pt.unl.fct.msp.elderlyhealth.model.MedicaoTensao;
import pt.unl.fct.msp.elderlyhealth.model.Missa;
import pt.unl.fct.msp.elderlyhealth.model.Papel;
import pt.unl.fct.msp.elderlyhealth.model.Preferencias;
import pt.unl.fct.msp.elderlyhealth.model.PrioridadeManutencao;
import pt.unl.fct.msp.elderlyhealth.model.Utilizador;
import pt.unl.fct.msp.elderlyhealth.repository.ContactoFamiliarRepository;
import pt.unl.fct.msp.elderlyhealth.repository.IdosoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.JogoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.MedicaoTensaoRepository;
import pt.unl.fct.msp.elderlyhealth.repository.UtilizadorRepository;
import pt.unl.fct.msp.elderlyhealth.service.AuthService;
import pt.unl.fct.msp.elderlyhealth.service.DocumentoService;
import pt.unl.fct.msp.elderlyhealth.service.ManutencaoService;
import pt.unl.fct.msp.elderlyhealth.service.MissaService;
import pt.unl.fct.msp.elderlyhealth.service.RefeicaoService;
import pt.unl.fct.msp.elderlyhealth.service.Tempo;
import pt.unl.fct.msp.elderlyhealth.service.TensaoArterialService;
import pt.unl.fct.msp.elderlyhealth.service.TurnoService;
import pt.unl.fct.msp.elderlyhealth.service.VisitaService;

@Component
@ConditionalOnProperty(name = "elderlyhealth.dados-demo", havingValue = "true", matchIfMissing = true)
public class DadosIniciais implements CommandLineRunner {
    private final IdosoRepository idosos;
    private final UtilizadorRepository utilizadores;
    private final MedicaoTensaoRepository medicoes;
    private final ContactoFamiliarRepository contactos;
    private final JogoRepository jogos;
    private final AuthService auth;
    private final DocumentoService documentos;
    private final TensaoArterialService tensao;
    private final MissaService missas;
    private final TurnoService turnos;
    private final VisitaService visitas;
    private final RefeicaoService refeicoes;
    private final ManutencaoService manutencao;
    private final Clock clock;

    public DadosIniciais(IdosoRepository idosos, UtilizadorRepository utilizadores, MedicaoTensaoRepository medicoes,
                         ContactoFamiliarRepository contactos, JogoRepository jogos, AuthService auth,
                         DocumentoService documentos, TensaoArterialService tensao, MissaService missas,
                         TurnoService turnos, VisitaService visitas, RefeicaoService refeicoes,
                         ManutencaoService manutencao, Clock clock) {
        this.idosos = idosos;
        this.utilizadores = utilizadores;
        this.medicoes = medicoes;
        this.contactos = contactos;
        this.jogos = jogos;
        this.auth = auth;
        this.documentos = documentos;
        this.tensao = tensao;
        this.missas = missas;
        this.turnos = turnos;
        this.visitas = visitas;
        this.refeicoes = refeicoes;
        this.manutencao = manutencao;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        if (!utilizadores.todos().isEmpty()) {
            return;
        }
        Idoso maria = idoso("Maria Silva", "234567899", LocalDate.of(1942, 5, 17), "Hipertensão; dieta hipossódica",
                "Q204", new Preferencias("Hipossódica", List.of("Penicilina"), "Prefere visitas à tarde"),
                new ContactoEmergencia("João Silva", "912345678", "Filho"));
        Idoso manuel = idoso("Manuel Ferreira", "256789010", LocalDate.of(1938, 11, 2), "Diabetes tipo 2; usa andarilho",
                "Q112", new Preferencias("Sem açúcar", List.of(), "Gosta de jogar às cartas"),
                new ContactoEmergencia("Rosa Ferreira", "936112233", "Filha"));

        auth.criarConta("Administração", "admin@elderlyhealth.pt", "admin2026", Papel.ADMIN);
        Utilizador rita = auth.criarConta("Enf. Rita Gomes", "enfermeira@elderlyhealth.pt", "enfermagem2026", Papel.ENFERMEIRO);
        Utilizador paulo = auth.criarConta("Paulo Santos", "tecnico@elderlyhealth.pt", "tecnico2026", Papel.TECNICO);
        Utilizador carlos = auth.criarConta("Carlos Mendes", "seguranca@elderlyhealth.pt", "seguranca2026", Papel.SEGURANCA);
        contacto(maria, "João Silva", "912345678", "joao.silva@mail.pt", "Filho");
        contacto(manuel, "Rosa Ferreira", "936112233", "rosa.ferreira@mail.pt", "Filha");
        Utilizador joao = auth.registar("João Silva", "joao.silva@mail.pt", "familia2026", Papel.FAMILIAR);
        Utilizador mariaConta = auth.criarConta("Maria Silva", "maria.silva@mail.pt", "idoso2026", Papel.IDOSO);
        mariaConta.getIdosoIds().add(maria.getId());
        utilizadores.guardar(mariaConta);

        historicoTensao(maria, new int[][] {{132, 84}, {128, 82}, {141, 88}, {136, 86}, {129, 80}, {145, 92},
                {138, 85}, {131, 83}, {127, 79}, {134, 84}, {139, 87}, {130, 81}, {126, 80}, {133, 82}});
        historicoTensao(manuel, new int[][] {{118, 76}, {121, 78}, {115, 74}, {119, 77}, {124, 79}, {117, 75},
                {122, 78}, {120, 76}, {116, 74}, {123, 79}, {119, 76}, {121, 77}, {118, 75}, {120, 78}});

        if (documentos.listar(maria.getId(), CategoriaDocumento.HISTORICO_CLINICO).isEmpty()) {
            documentos.guardarTexto(maria.getId(), CategoriaDocumento.HISTORICO_CLINICO, "resumo-clinico.txt",
                    "Resumo clínico — Maria Silva\n\nHipertensão arterial diagnosticada em 2009.\n"
                            + "Medicação: losartan 50 mg (manhã).\nAlergia: penicilina.\nDieta hipossódica.\n");
        }

        for (String nome : List.of("Xadrez", "Damas", "Dominó", "Cartas (sueca)", "Jogo da Glória", "Bingo", "Puzzle 500 peças")) {
            Jogo j = new Jogo();
            j.setNome(nome);
            j.setEstado(EstadoJogo.DISPONIVEL);
            jogos.guardar(j);
        }
        jogos.todos().stream().filter(j -> j.getNome().equals("Dominó")).forEach(j -> {
            j.setEstado(EstadoJogo.EM_USO);
            j.setIdosoId(manuel.getId());
            j.setRequisitadoEm(clock.instant());
            jogos.guardar(j);
        });

        LocalDate hoje = Tempo.hoje(clock);
        LocalDate domingo = hoje.with(TemporalAdjusters.next(DayOfWeek.SUNDAY));
        missas.criar(domingo.atTime(11, 0), "Capela da clínica", "Padre António", 30);
        missas.criar(hoje.with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY)).atTime(17, 0), "Capela da clínica", "Padre António", 3);
        Missa cheia = missas.criar(domingo.plusDays(7).atTime(11, 0), "Sala polivalente", "Diácono Luís", 1);
        missas.inscrever(rita, cheia.getId(), manuel.getId());

        LocalDate amanha = hoje.plusDays(1);
        turnos.propor(rita.getId(), amanha.atTime(8, 0), amanha.atTime(16, 0), "Enfermagem — piso 2");
        turnos.propor(rita.getId(), amanha.plusDays(1).atTime(8, 0), amanha.plusDays(1).atTime(16, 0), "Enfermagem — piso 2");
        turnos.propor(paulo.getId(), amanha.atTime(9, 0), amanha.atTime(17, 0), "Manutenção geral");
        turnos.propor(carlos.getId(), amanha.atTime(20, 0), amanha.plusDays(1).atTime(8, 0), "Segurança noturna");

        visitas.marcar(joao, maria.getId(), hoje.plusDays(2).atTime(15, 0), 60, "João Silva e Ana Silva");
        refeicoes.pedir(joao, maria.getId(), List.of("SEM_SAL"), "", "Prefere sopa sem sal ao jantar",
                List.of("ALMOCO", "JANTAR"), amanha, amanha.plusDays(13));
        manutencao.criar(rita, "Quarto Q112", "Lâmpada da casa de banho fundida", PrioridadeManutencao.MEDIA);
    }

    private void contacto(Idoso idoso, String nome, String telefone, String email, String parentesco) {
        ContactoFamiliar c = new ContactoFamiliar();
        c.setIdosoId(idoso.getId());
        c.setNome(nome);
        c.setTelefone(telefone);
        c.setEmail(email);
        c.setParentesco(parentesco);
        c.setAdicionadoEm(clock.instant());
        contactos.guardar(c);
    }

    private Idoso idoso(String nome, String nif, LocalDate nascimento, String info, String quarto,
                        Preferencias pref, ContactoEmergencia emergencia) {
        Idoso i = new Idoso();
        i.setNome(nome);
        i.setNif(nif);
        i.setDataNascimento(nascimento);
        i.setInformacaoMedica(info);
        i.setQuarto(quarto);
        i.setPreferencias(pref);
        i.setContactoEmergencia(emergencia);
        i.setRegistadoEm(clock.instant().minus(Duration.ofDays(30)));
        idosos.guardar(i);
        documentos.criarPastas(i);
        return i;
    }

    private void historicoTensao(Idoso idoso, int[][] valores) {
        Instant inicio = clock.instant().minus(Duration.ofDays(7));
        for (int k = 0; k < valores.length; k++) {
            MedicaoTensao m = new MedicaoTensao();
            m.setIdosoId(idoso.getId());
            m.setDispositivoId("tensiometro-" + idoso.getQuarto());
            m.setSistolica(valores[k][0]);
            m.setDiastolica(valores[k][1]);
            m.setPulso(68 + (k * 7) % 12);
            m.setClassificacao(tensao.classificar(valores[k][0], valores[k][1]));
            m.setRecomendacoes(List.of());
            m.setMedidoEm(inicio.plus(Duration.ofHours(12L * k)));
            medicoes.guardar(m);
        }
    }
}
