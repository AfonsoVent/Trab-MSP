# ElderlyHealth CPS — protótipo (Sprint 2)

Sistema ciberfísico de acompanhamento de idosos numa clínica geriátrica. Back-end em Spring Boot 3 (Java 17, Maven) e front-end estático servido pelo próprio Spring Boot.

## Correr

```
mvn spring-boot:run
```

Abrir http://localhost:8080.

Com HTTPS (TLS 1.3, certificado autoassinado incluído em `src/main/resources/keystore.p12`):

```
mvn spring-boot:run -Dspring-boot.run.profiles=https
```

Abrir https://localhost:8443 (aceitar o aviso do certificado).

Testes: `mvn test`.

### Contas de demonstração

| Perfil | E-mail | Palavra-passe |
|---|---|---|
| Família (filho da Maria Silva) | joao.silva@mail.pt | familia2026 |
| Idosa (Maria Silva) | maria.silva@mail.pt | idoso2026 |
| Enfermagem | enfermeira@elderlyhealth.pt | enfermagem2026 |
| Administração | admin@elderlyhealth.pt | admin2026 |
| Técnico de manutenção | tecnico@elderlyhealth.pt | tecnico2026 |
| Segurança | seguranca@elderlyhealth.pt | seguranca2026 |

## Perfis e permissões

| Perfil | O que pode fazer |
|---|---|
| Família | Ver os seus idosos (tensão, quedas, contactos, documentos, mensagens), inscrever idoso, adicionar contactos, marcar visitas, missa, jogos, refeição especial, pedido de manutenção. Só junta documentos em "Outros" e não apaga documentos. |
| Idoso | O mesmo que a família, exceto marcar visitas (só as vê). É o único que responde "Estou bem / Preciso de ajuda" a uma queda. |
| Enfermagem | Painel de alertas, registar atendimento de quedas e apoio de tensão grave, aprovar refeições, iniciar e assinar altas, agenda de visitas, simular dispositivos. |
| Administração | Tudo o que a enfermagem vê, validar altas (checkout), gerir turnos, missas, catálogo de jogos, contas da equipa e parâmetros do sistema. |
| Técnico | Pedidos de manutenção (resolver ou cancelar) e os seus turnos. |
| Segurança | Ocorrências do fogão (confirmar estabilização) e os seus turnos. |

Os parâmetros (limites de tensão, tempos dos timers, horário de visitas, monitorização, turnos) só podem ser alterados pela administração em `PUT /api/parametros`. As permissões são verificadas no back-end; o front-end apenas esconde o que o perfil não pode usar.

## Processos (BPMN) e API

| Processo | Endpoints |
|---|---|
| Registar conta do idoso | `/api/registos` |
| Adicionar contacto familiar | `/api/idosos/{id}/contactos-familiares` |
| Detetar queda | `/api/quedas`, `/{id}/resposta`, `/{id}/atendimento` |
| Monitorizar tensão arterial | `/api/tensao-arterial/medicoes`, `/medicoes/{id}/apoio`, `/alertas`, `/api/monitorizacao` |
| Desligar fogão automaticamente | `/api/fogao/ligado`, `/{id}/desligado`, `/{id}/estabilizacao` |
| Marcar visita | `/api/visitas`, `/{id}/cancelamento` |
| Marcar missa | `/api/missas`, `/{id}/inscricoes`, `/inscricoes/{id}/convidados` |
| Jogos de tabuleiro | `/api/jogos`, `/requisicoes`, `/desejos`, `/{id}/devolucao` |
| Pedido de manutenção | `/api/manutencao`, `/{id}/tratamento` |
| Refeição especial | `/api/refeicoes`, `/{id}/decisao` |
| Alta hospitalar | `/api/altas`, `/{id}/validacao`, `/{id}/pre-alta`, `/{id}/assinatura` |
| Gestão de turnos | `/api/turnos` |
| Contas da equipa e parâmetros | `/api/funcionarios`, `/api/parametros` |

Os dispositivos (sensor de quedas, esfigmomanómetro, placa de corte do fogão) enviam dados com o cabeçalho `X-Device-Key: dispositivo-demo-123`. No protótipo podem ser simulados na página "Dispositivos" (enfermagem e administração).

## Documentos e cifra

Cada idoso tem uma pasta `storage/idosos/idoso-{NIF}/` com as subpastas `historico-clinico`, `exames`, `receitas`, `relatorios` e `outros`. Os ficheiros são cifrados com AES-256-GCM. A chave é gerada em `storage/chave-aes256.key` no primeiro arranque, ou pode ser indicada em Base64 na propriedade `elderlyhealth.cripto.chave`. Relatórios de incidente de queda, relatórios de cuidados de tensão e documentos de alta são criados automaticamente pelo CPS nesta pasta.

## Códigos de erro

400 dados inválidos, 401 sem sessão, 403 sem permissão, 404 não existe, 409 passo fora de ordem ou sem vagas / em uso, 410 timer expirado, 413 ficheiro demasiado grande.
