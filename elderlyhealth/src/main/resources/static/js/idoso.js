import {
  ErroApi, api, apagar, enviarFicheiro, get, post,
} from './api.js';
import {
  CATEGORIA, CLASSIFICACAO, DESTINATARIO, ESTADO_QUEDA, anelContagem, avisar, clinico, confirmar, dataCompleta,
  dataCurta, dataHora, dialogo, esc, estadoPill, haQuanto, icone, idade, ocupado, tamanho, telefone,
  telefoneValido,
} from './ui.js';

let ESPERA_QUEDA = 60;
let ESPERA_CONTACTO = 60;

const SECOES = [
  { id: 'resumo', nome: 'Resumo', icone: 'casa', vista: secaoResumo },
  { id: 'tensao', nome: 'Tensão arterial', icone: 'pulso', vista: secaoTensao },
  { id: 'quedas', nome: 'Quedas', icone: 'queda', vista: secaoQuedas },
  { id: 'contactos', nome: 'Contactos', icone: 'pessoas', vista: secaoContactos },
  { id: 'documentos', nome: 'Documentos', icone: 'pasta', vista: secaoDocumentos },
  { id: 'mensagens', nome: 'Mensagens', icone: 'mensagem', vista: secaoMensagens },
];

const quedaAtiva = (q) => q.estado === 'AGUARDA_RESPOSTA_IDOSO' || q.estado === 'INCIDENTE_REGISTADO';
const primeiroNome = (n) => String(n || '').split(' ')[0];
const tracosDesenhados = new Set();

export async function vistaIdoso(ctx, id, secaoId) {
  ESPERA_QUEDA = ctx.parametros?.respostaQuedaSegundos || 60;
  ESPERA_CONTACTO = ctx.parametros?.confirmacaoContactoSegundos || 60;
  const secao = SECOES.find((s) => s.id === secaoId) || SECOES[0];
  const main = ctx.conteudo;
  main.innerHTML = `<div id="faixa"></div>
    <nav class="separadores" aria-label="Secções da ficha"></nav>
    <section id="secao" style="display:grid;gap:1.4rem"></section>`;

  const st = {
    ctx, id, secao, resumo: null, medicoes: [], quedas: [], desenhada: false,
    faixa: main.querySelector('#faixa'), nav: main.querySelector('.separadores'), alvo: main.querySelector('#secao'),
    atualizar: null,
  };
  st.recarregar = async () => {
    await carregar(st);
    desenharFaixa(st);
    desenharSeparadores(st);
    await st.atualizar?.();
  };

  await carregar(st);
  desenharFaixa(st);
  desenharSeparadores(st);
  await secao.vista(st);

  const polling = setInterval(async () => {
    try {
      await carregar(st);
      desenharFaixa(st);
      desenharSeparadores(st);
      await st.atualizar?.();
    } catch { }
  }, 5000);
  const relogio = setInterval(() => atualizarContagens(st), 1000);
  ctx.aoSair(() => { clearInterval(polling); clearInterval(relogio); });
}

async function carregar(st) {
  const [resumo, medicoes, quedas] = await Promise.all([
    get(`/api/idosos/${st.id}`),
    get(`/api/tensao-arterial/idosos/${st.id}`),
    get(`/api/quedas?idosoId=${st.id}`),
  ]);
  Object.assign(st, { resumo, medicoes, quedas: quedas.sort((a, b) => b.id - a.id) });
}

function desenharFaixa(st) {
  const { idoso, ultimaMedicao: t } = st.resumo;
  const ativa = st.quedas.find(quedaAtiva);
  let tom = 'calma';
  let estado = 'Tudo calmo';
  if (t?.classificacao === 'ALERTA_NAO_GRAVE') { tom = 'atencao'; estado = 'Tensão fora do normal'; }
  if (t?.classificacao === 'ALERTA_GRAVE') { tom = 'alerta'; estado = t.sistolica < 90 ? 'Tensão muito baixa' : 'Tensão muito alta'; }
  if (ativa) { tom = 'alerta'; estado = ativa.estado === 'INCIDENTE_REGISTADO' ? 'Enfermagem a caminho' : 'Possível queda detetada'; }
  if (!idoso.ativo) { tom = 'calma'; estado = 'Alta concluída: caso arquivado'; }

  const anos = idade(idoso.dataNascimento);
  st.faixa.innerHTML = `
    <header class="faixa faixa--${tom}">
      <div>
        <p class="faixa__estado"><span class="ponto"></span>${esc(estado)}</p>
        <h1>${esc(idoso.nome)}</h1>
        <p class="faixa__dados">
          ${idoso.quarto ? `<span>Quarto <b>${esc(idoso.quarto)}</b></span>` : ''}
          ${anos ? `<span><b>${anos}</b> anos</span>` : ''}
          ${t?.estadoApoio === 'AGUARDA_APOIO' ? '<span><b>Enfermagem chamada</b> por tensão grave</span>' : ''}
          <span><b>${st.resumo.contactosFamiliares}</b> ${st.resumo.contactosFamiliares === 1 ? 'contacto familiar' : 'contactos familiares'}</span>
        </p>
      </div>
      <div class="faixa__tensao">
        ${t ? `<p class="rotulo">Última tensão arterial</p>
          <p class="valor">${t.sistolica}/${t.diastolica}<small>mmHg</small></p>
          <p class="quando">${esc(haQuanto(t.medidoEm))}${t.pulso ? `, pulso ${t.pulso}` : ''}</p>`
        : '<p class="rotulo">Ainda sem medições de tensão</p>'}
      </div>
      ${ativa ? blocoQueda(st, ativa) : ''}
      ${tracoTensao(st.medicoes, !st.desenhada && !tracosDesenhados.has(st.id))}
    </header>`;
  st.desenhada = true;
  tracosDesenhados.add(st.id);
  ligarAcoesQueda(st, st.faixa);
}

function tracoTensao(medicoes, animar) {
  const ultimas = medicoes.slice(-16);
  if (ultimas.length < 2) return '<svg class="faixa__traco" viewBox="0 0 1000 74" aria-hidden="true"></svg>';
  const vals = ultimas.map((m) => m.sistolica);
  const min = Math.min(...vals) - 8;
  const max = Math.max(...vals) + 8;
  const pts = vals.map((v, i) => {
    const x = (i / (vals.length - 1)) * 1000;
    const y = 66 - ((v - min) / (max - min)) * 56;
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  }).join(' ');
  return `<svg class="faixa__traco" viewBox="0 0 1000 74" preserveAspectRatio="none" aria-hidden="true">
    <polygon class="area" points="0,74 ${pts} 1000,74"/>
    <polyline class="${animar ? 'desenho' : ''}" points="${pts}"/></svg>`;
}

function restanteQueda(q) {
  const passou = (Date.now() - new Date(q.detetadoEm).getTime()) / 1000;
  return Math.max(0, Math.ceil(ESPERA_QUEDA - passou));
}

function blocoQueda(st, q) {
  const equipa = st.ctx.equipa;
  const nome = primeiroNome(st.resumo.idoso.nome);
  if (q.estado === 'AGUARDA_RESPOSTA_IDOSO') {
    const eIdoso = st.ctx.utilizador.papel === 'IDOSO';
    const pergunta = eIdoso ? 'Está bem?' : `À espera da resposta de ${nome}`;
    const texto = eIdoso
      ? `O sensor detetou uma possível queda ${haQuanto(q.detetadoEm)}. Sem resposta, a enfermagem é alertada automaticamente.`
      : `O sensor detetou uma possível queda ${haQuanto(q.detetadoEm)}. Só ${nome} pode responder; sem resposta, a enfermagem é alertada automaticamente.`;
    return `<div class="alerta-queda" data-queda="${q.id}" data-detetado="${esc(q.detetadoEm)}">
      ${anelContagem(restanteQueda(q), ESPERA_QUEDA)}
      <div><h2>${esc(pergunta)}</h2>
        <p class="suave">${esc(texto)}</p></div>
      <div class="acoes">${eIdoso ? `
        <button class="btn btn--sec btn--grande" data-responder="false">Estou bem</button>
        <button class="btn btn--perigo btn--grande" data-responder="true">Preciso de ajuda</button>` : ''}
      </div></div>`;
  }
  return `<div class="alerta-queda" data-queda="${q.id}">
    <span class="icone-redondo icone-redondo--alerta" style="width:64px;height:64px">${icone('equipa')}</span>
    <div><h2>A enfermagem foi alertada</h2>
      <p class="suave">${q.escaladoPorTimeout ? 'Não houve resposta ao alerta de queda' : 'Foi pedida ajuda depois da queda'}. Incidente registado ${esc(dataHora(q.registadoEm))}${q.quarto ? `, quarto ${esc(q.quarto)}` : ''}.</p></div>
    <div class="acoes">${equipa ? '<button class="btn btn--grande" data-atendimento>Registar atendimento</button>' : ''}</div></div>`;
}

function ligarAcoesQueda(st, raiz) {
  raiz.querySelectorAll('[data-responder]').forEach((b) => b.addEventListener('click', async () => {
    const id = b.closest('[data-queda]').dataset.queda;
    const precisaAjuda = b.dataset.responder === 'true';
    await ocupado(b, async () => {
      try {
        await post(`/api/quedas/${id}/resposta`, { precisaAjuda });
        avisar(precisaAjuda ? 'Pedido de ajuda enviado. A enfermagem foi alertada.' : 'Incidente descartado. Ainda bem que está tudo bem.');
        await st.recarregar();
      } catch (e) { avisar(e.message, 'erro'); await st.recarregar(); }
    });
  }));
  raiz.querySelectorAll('[data-atendimento]').forEach((b) => b.addEventListener('click', () => {
    const id = Number(b.closest('[data-queda]').dataset.queda);
    abrirRegistoAtendimento(st.quedas.find((q) => q.id === id), st.ctx, st.resumo.idoso, st.recarregar);
  }));
}

function atualizarContagens(st) {
  st.faixa.querySelectorAll('[data-detetado]').forEach((el) => {
    const restante = restanteQueda({ detetadoEm: el.dataset.detetado });
    const anel = el.querySelector('.contagem');
    if (anel) anel.outerHTML = anelContagem(restante, ESPERA_QUEDA);
  });
}

export function abrirApoioTensao(medicao, ctx, idoso, depois) {
  const { caixa, fechar } = dialogo(`
    <div class="cabeca"><span class="icone-redondo icone-redondo--alerta" style="width:3rem;height:3rem">${icone('pulso')}</span>
      <div><h2>Registar apoio prestado</h2><p class="suave">${esc(idoso?.nome || '')}: tensão ${medicao.sistolica}/${medicao.diastolica} mmHg</p></div></div>
    <form novalidate style="display:grid;gap:1rem">
      <div class="mensagem-erro" hidden data-erro></div>
      <p class="suave">Apoio prestado por <b>${esc(ctx.utilizador.nome)}</b></p>
      <label class="campo"><span>O que foi feito</span><textarea name="notas" required placeholder="Medicação, repouso, nova medição, se precisa de vigilância…"></textarea>
        <small>O CPS gera o relatório de cuidados e guarda-o nos documentos do idoso.</small></label>
      <div class="acoes"><button type="button" class="btn btn--sec" data-fechar>Cancelar</button><button class="btn" type="submit">Registar apoio</button></div>
    </form>`);
  const form = caixa.querySelector('form');
  form.notas.focus();
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const erro = form.querySelector('[data-erro]');
    if (!form.notas.value.trim()) { erro.textContent = 'Descreva o apoio prestado.'; erro.hidden = false; return; }
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        await post(`/api/tensao-arterial/medicoes/${medicao.id}/apoio`, { notas: form.notas.value.trim() });
        fechar();
        avisar('Apoio registado. O relatório de cuidados foi guardado.');
        await depois?.();
      } catch (ex) { erro.textContent = ex.message; erro.hidden = false; }
    });
  });
}

export function abrirRegistoAtendimento(queda, ctx, idoso, depois) {
  const { caixa, fechar } = dialogo(`
    <div class="cabeca"><span class="icone-redondo icone-redondo--alerta" style="width:3rem;height:3rem">${icone('queda')}</span>
      <div><h2>Registar atendimento</h2><p class="suave">${esc(idoso?.nome || '')}${queda.quarto ? `, quarto ${esc(queda.quarto)}` : ''}</p></div></div>
    <form novalidate style="display:grid;gap:1rem">
      <div class="mensagem-erro" hidden data-erro></div>
      <p class="suave">Atendido por <b>${esc(ctx.utilizador.nome)}</b></p>
      <label class="campo"><span>O que aconteceu</span><textarea name="relatorio" required placeholder="Estado em que encontrou o idoso, o que foi feito, se precisa de vigilância…"></textarea>
        <small>O relatório de incidente nos documentos do idoso é atualizado com este atendimento.</small></label>
      <div class="acoes"><button type="button" class="btn btn--sec" data-fechar>Cancelar</button><button class="btn" type="submit">Registar atendimento</button></div>
    </form>`);
  const form = caixa.querySelector('form');
  form.relatorio.focus();
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const erro = form.querySelector('[data-erro]');
    if (!form.relatorio.value.trim()) {
      erro.textContent = 'Descreva o atendimento.';
      erro.hidden = false;
      return;
    }
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        await post(`/api/quedas/${queda.id}/atendimento`, { relatorio: form.relatorio.value.trim() });
        fechar();
        avisar('Atendimento registado no relatório do incidente.');
        await depois?.();
      } catch (ex) { erro.textContent = ex.message; erro.hidden = false; }
    });
  });
}

function desenharSeparadores(st) {
  const ativas = st.quedas.filter(quedaAtiva).length;
  st.nav.innerHTML = SECOES.map((s) => `
    <a href="#/idoso/${st.id}/${s.id}" ${s.id === st.secao.id ? 'aria-current="page"' : ''}>${esc(s.nome)}
      ${s.id === 'quedas' && ativas ? `<span class="contador" aria-label="${ativas} ativas">${ativas}</span>` : ''}</a>`).join('');
}

const ICONE_REF = {
  QUEDA: ['queda', 'alerta'], TENSAO: ['pulso', ''], CONTACTO: ['pessoas', ''], REGISTO: ['visto', ''], VISITA: ['calendario', ''],
  MISSA: ['igreja', ''], JOGO: ['jogo', ''], REFEICAO: ['refeicao', ''], ALTA: ['alta', ''], FOGAO: ['fogo', 'alerta'], MANUTENCAO: ['chave', ''],
};

function itemNotificacao(n) {
  const [ic, tom] = ICONE_REF[(n.referencia || '').split('#')[0]] || ['mensagem', 'neutro'];
  const tomFinal = /URGENTE|QUEDA:|ALERTA SONORO/.test(n.mensagem) ? 'alerta' : tom;
  return `<li><span class="icone-redondo ${tomFinal ? `icone-redondo--${tomFinal}` : ''}">${icone(ic)}</span>
    <div><p>${esc(n.mensagem)}</p><p><time datetime="${esc(n.criadaEm)}">${esc(dataHora(n.criadaEm))}</time><span class="para">, ${esc((DESTINATARIO[n.destinatario] || '').toLowerCase())}</span></p></div></li>`;
}

async function secaoResumo(st) {
  const i = st.resumo.idoso;
  const p = i.preferencias || {};
  const ce = i.contactoEmergencia;
  st.alvo.innerHTML = `
    <div class="duas-colunas">
      <section class="painel">
        <div class="painel__topo"><h2>Últimos acontecimentos</h2><a href="#/idoso/${st.id}/mensagens">Ver todas as mensagens</a></div>
        <ul class="linha-tempo" data-acontecimentos><li><span></span><p class="suave">A carregar…</p></li></ul>
      </section>
      <section class="painel">
        <h2>Ficha</h2>
        <dl class="ficha">
          <dt>Nascimento</dt><dd>${i.dataNascimento ? esc(new Date(i.dataNascimento).toLocaleDateString('pt-PT')) : '—'}</dd>
          <dt>NIF</dt><dd class="num">${esc(i.nif)}</dd>
          <dt>Informação médica</dt><dd>${esc(i.informacaoMedica || '—')}</dd>
          <dt>Dieta</dt><dd>${esc(p.dieta || '—')}</dd>
          <dt>Alergias</dt><dd>${p.alergias?.length ? esc(p.alergias.join(', ')) : 'Nenhuma indicada'}</dd>
          <dt>Observações</dt><dd>${esc(p.observacoes || '—')}</dd>
          <dt>Emergência</dt><dd>${ce ? `${esc(ce.nome)}${ce.parentesco ? ` (${esc(ce.parentesco)})` : ''}<br><a href="tel:${esc(ce.telefone)}">${esc(telefone(ce.telefone))}</a>` : '—'}</dd>
        </dl>
      </section>
    </div>`;
  const lista = st.alvo.querySelector('[data-acontecimentos]');
  st.atualizar = async () => {
    const notas = await get(`/api/notificacoes?idosoId=${st.id}`);
    lista.innerHTML = notas.length
      ? notas.slice(0, 7).map(itemNotificacao).join('')
      : '<li><span class="icone-redondo icone-redondo--neutro">' + icone('mensagem') + '</span><div><p>Sem acontecimentos recentes.</p><p class="suave pequeno">Alertas, medições e confirmações aparecem aqui.</p></div></li>';
  };
  await st.atualizar();
}

function grafico(medicoes, p) {
  const dados = medicoes.slice(-20);
  if (dados.length < 2) return '<div class="vazio"><b>Ainda não há medições suficientes</b><p>O gráfico aparece a partir da segunda medição.</p></div>';
  const W = 760; const H = 280; const pl = 46; const pr = 14; const pt = 14; const pb = 36;
  const yMin = 40; const yMax = 200;
  const x = (k) => pl + (k / (dados.length - 1)) * (W - pl - pr);
  const y = (v) => pt + (1 - (Math.min(yMax, Math.max(yMin, v)) - yMin) / (yMax - yMin)) * (H - pt - pb);
  const linha = (campo) => dados.map((m, k) => `${x(k).toFixed(1)},${y(m[campo]).toFixed(1)}`).join(' ');
  const cor = { NORMAL: '#1e6b5c', ALERTA_NAO_GRAVE: '#c8861d', ALERTA_GRAVE: '#ad3127' };
  const passo = Math.ceil(dados.length / 7);
  const baixa = p?.tensaoSistolicaBaixa ?? 90;
  const alta = p?.tensaoSistolicaAlta ?? 140;
  const refs = [p?.tensaoDiastolicaBaixa ?? 60, baixa, alta, p?.tensaoSistolicaGrave ?? 180].map((v) => `<line class="ref" x1="${pl}" x2="${W - pr}" y1="${y(v)}" y2="${y(v)}"/><text class="eixo" x="${pl - 8}" y="${y(v) + 4}" text-anchor="end">${v}</text>`).join('');
  const etiquetas = dados.map((m, k) => (k % passo === 0 || k === dados.length - 1
    ? `<text class="eixo" x="${x(k)}" y="${H - 10}" text-anchor="middle">${esc(dataCurta(m.medidoEm))}</text>` : '')).join('');
  const pontos = dados.map((m, k) => `<circle cx="${x(k).toFixed(1)}" cy="${y(m.sistolica).toFixed(1)}" r="${m.classificacao === 'NORMAL' ? 4 : 6}" fill="${cor[m.classificacao]}"><title>${m.sistolica}/${m.diastolica} mmHg, ${esc(dataHora(m.medidoEm))}</title></circle>`).join('');
  return `<svg class="grafico" viewBox="0 0 ${W} ${H}" role="img" aria-label="Evolução da tensão arterial nas últimas ${dados.length} medições">
    <rect class="zona" x="${pl}" y="${y(alta)}" width="${W - pl - pr}" height="${y(baixa) - y(alta)}" rx="4"/>
    ${refs}${etiquetas}
    <polyline class="diastolica" points="${linha('diastolica')}"/>
    <polyline class="sistolica" points="${linha('sistolica')}"/>
    ${pontos}</svg>`;
}

async function secaoTensao(st) {
  const p = st.ctx.parametros || {};
  st.alvo.innerHTML = `
    <section class="painel">
      <div class="painel__topo"><h2>Evolução</h2>
        <div class="legenda"><span><i></i>Sistólica</span><span><i class="d"></i>Diastólica</span><span><i class="z"></i>Sistólica normal (${p.tensaoSistolicaBaixa ?? 90} a ${p.tensaoSistolicaAlta ?? 140})</span></div></div>
      <div data-grafico></div>
      <p class="suave pequeno" data-monitorizacao></p>
    </section>
    <section class="painel">
      <h2>Medições</h2>
      <div class="tabela-wrap" data-tabela></div>
    </section>`;

  const mon = await get('/api/monitorizacao').catch(() => null);
  if (mon) {
    st.alvo.querySelector('[data-monitorizacao]').textContent = `Monitorização contínua das ${mon.horaInicio}h às ${mon.horaFim}h, a cada ${mon.intervaloMinutos} minutos${mon.ativa ? ' (a decorrer agora)' : ' (fora do horário)'}.`;
  }

  st.atualizar = async () => {
    st.alvo.querySelector('[data-grafico]').innerHTML = grafico(st.medicoes, p);
    const linhas = [...st.medicoes].reverse();
    st.alvo.querySelector('[data-tabela]').innerHTML = linhas.length ? `<table>
      <thead><tr><th>Quando</th><th>Tensão</th><th>Pulso</th><th>Estado</th><th>Recomendações e apoio</th></tr></thead>
      <tbody>${linhas.slice(0, 40).map((m) => `<tr data-medicao="${m.id}">
        <td>${esc(dataHora(m.medidoEm))}</td>
        <td><span class="grande">${m.sistolica}/${m.diastolica}</span> <span class="suave pequeno">mmHg</span></td>
        <td class="num">${m.pulso ?? '—'}</td>
        <td>${estadoPill(CLASSIFICACAO[m.classificacao])}</td>
        <td class="pequeno">${m.estadoApoio === 'AGUARDA_APOIO'
    ? `<span class="estado estado--alerta">À espera de apoio</span>${st.ctx.equipa ? ' <button class="btn btn--pequeno" data-apoio>Registar apoio</button>' : ''}`
    : m.estadoApoio === 'APOIO_PRESTADO' ? `<b>${esc(m.apoioPor)}:</b> ${esc(m.apoioNotas)}` : ''}
          ${m.recomendacoes?.length ? `<div>${esc(m.recomendacoes.join('; '))}</div>` : (m.estadoApoio ? '' : '<span class="suave">—</span>')}</td></tr>`).join('')}</tbody></table>`
      : '<div class="vazio"><b>Sem medições</b><p>As medições do tensiómetro aparecem aqui automaticamente.</p></div>';
    st.alvo.querySelectorAll('[data-apoio]').forEach((b) => b.addEventListener('click', () => {
      const m = st.medicoes.find((x) => x.id === Number(b.closest('[data-medicao]').dataset.medicao));
      abrirApoioTensao(m, st.ctx, st.resumo.idoso, st.recarregar);
    }));
  };
  await st.atualizar();
}

async function secaoQuedas(st) {
  st.alvo.innerHTML = `
    <section class="painel">
      <h2>Registo de quedas</h2>
      <p class="suave pequeno">O sensor de movimento e o acelerómetro detetam quedas automaticamente. ${esc(primeiroNome(st.resumo.idoso.nome))} tem ${ESPERA_QUEDA} segundos para responder; sem resposta, a enfermagem é alertada.</p>
      <ul class="lista" data-lista></ul>
    </section>`;

  const lista = st.alvo.querySelector('[data-lista]');
  st.atualizar = async () => {
    lista.innerHTML = st.quedas.length ? st.quedas.map((q) => {
      const info = ESTADO_QUEDA[q.estado];
      return `<li data-queda="${q.id}">
        <span class="icone-redondo ${quedaAtiva(q) ? 'icone-redondo--alerta' : 'icone-redondo--neutro'}" style="width:3rem;height:3rem">${icone('queda')}</span>
        <div>
          <p class="titulo">Queda detetada ${esc(dataHora(q.detetadoEm))} ${estadoPill(info)}</p>
          <p class="detalhe">${q.sensorId ? `<span>Sensor ${esc(q.sensorId)}</span>` : ''}${q.quarto ? `<span>Quarto ${esc(q.quarto)}</span>` : ''}
            ${q.estado !== 'DESCARTADO' && q.registadoEm ? `<span>Enfermagem alertada ${esc(dataHora(q.registadoEm))}${q.escaladoPorTimeout ? ' (sem resposta)' : ''}</span>` : ''}</p>
          ${q.relatorio ? `<p class="pequeno" style="margin-top:.4rem"><b>${esc(q.enfermeiro)}:</b> ${esc(q.relatorio)}</p>` : ''}
        </div>
        <div class="acoes-linha">${q.estado === 'INCIDENTE_REGISTADO' && st.ctx.equipa ? '<button class="btn btn--pequeno" data-atendimento>Registar atendimento</button>' : ''}</div>
      </li>`;
    }).join('') : '<li><span></span><div class="vazio" style="padding:0"><b>Sem quedas registadas</b><p>Quando o sensor detetar uma queda, ela aparece aqui.</p></div><span></span></li>';
    ligarAcoesQueda(st, lista);
  };
  await st.atualizar();
}

async function secaoContactos(st) {
  st.alvo.innerHTML = `
    <div class="duas-colunas">
      <section class="painel">
        <h2>Contactos familiares</h2>
        <ul class="lista" data-lista></ul>
      </section>
      <section class="painel">
        <h2>Adicionar contacto</h2>
        <form novalidate style="display:grid;gap:1rem">
          <div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>Nome</span><input name="nome" required></label>
          <label class="campo"><span>Parentesco</span><input name="parentesco" placeholder="Ex.: Neta" required></label>
          <label class="campo"><span>Telefone</span><input name="telefone" type="tel" placeholder="912 345 678" required></label>
          <label class="campo"><span>E-mail <span class="suave">(opcional)</span></span><input name="email" type="email"></label>
          <p class="suave pequeno">Depois de enviar, tem ${ESPERA_CONTACTO} segundos para confirmar a adição.</p>
          <div><button class="btn" type="submit">${icone('mais')}Adicionar contacto</button></div>
        </form>
      </section>
    </div>`;
  const lista = st.alvo.querySelector('[data-lista]');
  const form = st.alvo.querySelector('form');
  const erro = form.querySelector('[data-erro]');

  st.atualizar = async () => {
    const contactos = await get(`/api/idosos/${st.id}/contactos-familiares`);
    lista.innerHTML = contactos.length ? contactos.map((c) => `<li>
      <span class="icone-redondo" style="width:2.8rem;height:2.8rem">${icone('pessoas')}</span>
      <div><p class="titulo">${esc(c.nome)}</p>
        <p class="detalhe"><span>${esc(c.parentesco)}</span><a href="tel:${esc(c.telefone)}">${esc(telefone(c.telefone))}</a>${c.email ? `<a href="mailto:${esc(c.email)}">${esc(c.email)}</a>` : ''}</p></div>
      <span></span></li>`).join('')
      : '<li><span></span><div class="vazio" style="padding:0"><b>Ainda sem contactos familiares</b><p>Adicione quem deve ser avisado em caso de alerta.</p></div><span></span></li>';
  };
  await st.atualizar();

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    erro.hidden = true;
    const dados = {
      nome: form.nome.value.trim(), parentesco: form.parentesco.value.trim(),
      telefone: form.telefone.value.trim(), email: form.email.value.trim() || null,
    };
    if (!dados.nome || !dados.parentesco) { erro.textContent = 'Preencha o nome e o parentesco.'; erro.hidden = false; return; }
    if (!telefoneValido(dados.telefone)) { erro.textContent = 'O telefone não é válido (ex.: 912 345 678).'; erro.hidden = false; return; }
    if (dados.email && !/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(dados.email)) { erro.textContent = 'O e-mail não é válido.'; erro.hidden = false; return; }
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        const pedido = await post(`/api/idosos/${st.id}/contactos-familiares/pedidos`, dados);
        pedirConfirmacao(st, pedido, () => form.reset());
      } catch (ex) { erro.textContent = ex.message; erro.hidden = false; }
    });
  });
}

function pedirConfirmacao(st, pedido, aoConfirmar) {
  const d = pedido.dados;
  let decidido = false;
  let relogio;
  const { caixa, fechar } = dialogo(`
    <div class="cabeca"><div data-anel>${anelContagem(ESPERA_CONTACTO, ESPERA_CONTACTO)}</div>
      <div><h2>Confirmar novo contacto</h2><p class="suave">Para ${esc(st.resumo.idoso.nome)}</p></div></div>
    <dl class="ficha"><dt>Nome</dt><dd>${esc(d.nome)}</dd><dt>Parentesco</dt><dd>${esc(d.parentesco)}</dd>
      <dt>Telefone</dt><dd>${esc(telefone(d.telefone))}</dd>${d.email ? `<dt>E-mail</dt><dd>${esc(d.email)}</dd>` : ''}</dl>
    <div class="mensagem-erro" hidden data-erro></div>
    <div class="acoes" data-botoes><button class="btn btn--sec" data-nao>Cancelar</button><button class="btn" data-sim autofocus>Confirmar contacto</button></div>`,
  { aoFechar: () => { clearInterval(relogio); if (!decidido) responder(false, true); } });

  const anel = caixa.querySelector('[data-anel]');
  const inicio = new Date(pedido.criadoEm).getTime();
  const tick = () => {
    const restante = Math.max(0, Math.ceil(ESPERA_CONTACTO - (Date.now() - inicio) / 1000));
    anel.innerHTML = anelContagem(restante, ESPERA_CONTACTO);
    if (restante === 0) {
      clearInterval(relogio);
      decidido = true;
      caixa.querySelector('[data-erro]').textContent = 'O tempo para confirmar terminou e o contacto não foi adicionado. Pode voltar a adicioná-lo.';
      caixa.querySelector('[data-erro]').hidden = false;
      caixa.querySelector('[data-botoes]').innerHTML = '<button class="btn" data-fechar>Fechar</button>';
      caixa.querySelector('[data-fechar]').addEventListener('click', fechar);
    }
  };
  relogio = setInterval(tick, 1000);

  async function responder(confirmado, silencioso = false) {
    decidido = true;
    try {
      await post(`/api/idosos/${st.id}/contactos-familiares/pedidos/${pedido.id}/confirmacao`, { confirmado });
      if (!silencioso) {
        avisar(confirmado ? `${d.nome} foi adicionado aos contactos familiares.` : 'Adição cancelada.');
      }
      if (confirmado) aoConfirmar?.();
      await st.recarregar();
    } catch (ex) {
      if (!silencioso) avisar(ex instanceof ErroApi && ex.status === 410 ? 'O tempo para confirmar terminou. Volte a adicionar o contacto.' : ex.message, 'erro');
    }
  }
  caixa.querySelector('[data-sim]').addEventListener('click', async (e) => {
    await ocupado(e.currentTarget, () => responder(true));
    fechar();
  });
  caixa.querySelector('[data-nao]').addEventListener('click', async () => {
    await responder(false);
    fechar();
  });
}

function tipoBadge(nome) {
  const ext = nome.split('.').pop().toLowerCase();
  const classe = ext === 'pdf' ? 'pdf' : ['png', 'jpg', 'jpeg'].includes(ext) ? 'img' : ['txt', 'csv'].includes(ext) ? 'txt' : '';
  return `<span class="tipo-ficheiro ${classe ? `tipo-ficheiro--${classe}` : ''}" aria-hidden="true">${esc(ext.toUpperCase().slice(0, 4))}</span>`;
}

async function secaoDocumentos(st) {
  let filtro = null;
  const podeTudo = clinico(st.ctx.utilizador);
  const categoriasEnvio = podeTudo ? Object.entries(CATEGORIA) : [['OUTROS', CATEGORIA.OUTROS]];
  st.alvo.innerHTML = `
    <section class="painel">
      <div class="painel__topo"><div><h2>Documentos</h2>
        <p class="suave pequeno" style="margin-top:.25rem">Pasta de ${esc(st.resumo.idoso.nome)}: <span class="num">storage/idosos/idoso-${esc(st.resumo.idoso.nif)}/</span></p></div>
        <span class="estado">${icone('cadeado', 'mini')}Cifrados com AES-256</span></div>
      <div class="zona-largar" data-zona>
        <span class="icone-redondo">${icone('enviar')}</span>
        <div><b>Arraste ficheiros para aqui</b><p class="suave pequeno">PDF, imagens, Word, Excel ou texto, até 10 MB.${podeTudo ? '' : ' A família só pode juntar documentos em "Outros"; os documentos clínicos são geridos pela equipa.'}</p></div>
        <div class="controlos">
          <label class="vh" for="categoria-envio">Guardar em</label>
          <select id="categoria-envio" data-categoria>${categoriasEnvio.map(([k, v]) => `<option value="${k}">${esc(v)}</option>`).join('')}</select>
          <label class="btn btn--sec" style="cursor:pointer">Escolher ficheiros<input type="file" multiple hidden data-ficheiro accept=".pdf,.png,.jpg,.jpeg,.txt,.doc,.docx,.xls,.xlsx,.csv,.odt"></label>
        </div>
      </div>
      <div class="filtros" data-filtros role="group" aria-label="Filtrar por categoria"></div>
      <ul class="lista" data-lista></ul>
    </section>`;

  const zona = st.alvo.querySelector('[data-zona]');
  const lista = st.alvo.querySelector('[data-lista]');
  const filtros = st.alvo.querySelector('[data-filtros]');
  const seletor = st.alvo.querySelector('[data-categoria]');
  const base = `/api/idosos/${st.id}/documentos`;

  async function enviar(ficheiros) {
    for (const f of ficheiros) {
      const fd = new FormData();
      fd.append('categoria', seletor.value);
      fd.append('ficheiro', f);
      try {
        const d = await enviarFicheiro(base, fd);
        avisar(`${d.nome} guardado em ${CATEGORIA[d.categoria]}.`);
      } catch (ex) { avisar(`${f.name}: ${ex.message}`, 'erro'); }
    }
    await desenharLista();
  }

  st.alvo.querySelector('[data-ficheiro]').addEventListener('change', (e) => { enviar([...e.target.files]); e.target.value = ''; });
  ['dragenter', 'dragover'].forEach((t) => zona.addEventListener(t, (e) => { e.preventDefault(); zona.classList.add('ativa'); }));
  ['dragleave', 'drop'].forEach((t) => zona.addEventListener(t, (e) => { e.preventDefault(); zona.classList.remove('ativa'); }));
  zona.addEventListener('drop', (e) => enviar([...e.dataTransfer.files]));

  async function desenharLista() {
    const todos = await get(base);
    const contagem = (k) => todos.filter((d) => d.categoria === k).length;
    filtros.innerHTML = [['', 'Todos', todos.length], ...Object.entries(CATEGORIA).map(([k, v]) => [k, v, contagem(k)])]
      .map(([k, v, n]) => `<button type="button" class="chip" data-filtro="${k}" aria-pressed="${(filtro || '') === k}">${esc(v)}<span>${n}</span></button>`).join('');
    filtros.querySelectorAll('[data-filtro]').forEach((b) => b.addEventListener('click', () => { filtro = b.dataset.filtro || null; desenharLista(); }));

    const visiveis = todos.filter((d) => !filtro || d.categoria === filtro);
    lista.innerHTML = visiveis.length ? visiveis.map((d) => `<li data-cat="${d.categoria}" data-nome="${esc(d.nome)}">
      ${tipoBadge(d.nome)}
      <div><p class="titulo">${esc(d.nome)}</p>
        <p class="detalhe"><span>${esc(CATEGORIA[d.categoria])}</span><span>${esc(tamanho(d.tamanhoBytes))}</span><span title="${esc(dataCompleta(d.carregadoEm))}">${esc(dataHora(d.carregadoEm))}</span></p></div>
      <div class="acoes-linha">
        <button class="btn btn--sec btn--icone" data-abrir title="Abrir">${icone('olho')}<span class="vh">Abrir ${esc(d.nome)}</span></button>
        <button class="btn btn--sec btn--icone" data-descarregar title="Descarregar">${icone('descarregar')}<span class="vh">Descarregar ${esc(d.nome)}</span></button>
        ${podeTudo ? `<button class="btn btn--sec btn--icone" data-apagar title="Apagar">${icone('lixo')}<span class="vh">Apagar ${esc(d.nome)}</span></button>` : ''}
      </div></li>`).join('')
      : `<li><span></span><div class="vazio" style="padding:0"><b>${filtro ? `Sem documentos em ${esc(CATEGORIA[filtro])}` : 'A pasta está vazia'}</b><p>Arraste um ficheiro para a zona acima para o guardar.</p></div><span></span></li>`;

    lista.querySelectorAll('li[data-nome]').forEach((li) => {
      const url = `${base}/${li.dataset.cat}/${encodeURIComponent(li.dataset.nome)}`;
      li.querySelector('[data-abrir]').addEventListener('click', async () => {
        const janela = window.open('', '_blank');
        try {
          const blob = await api('GET', `${url}?inline=true`);
          const u = URL.createObjectURL(blob);
          if (janela) janela.location = u; else window.location.assign(u);
        } catch (ex) { janela?.close(); avisar(ex.message, 'erro'); }
      });
      li.querySelector('[data-descarregar]').addEventListener('click', async () => {
        try {
          const blob = await api('GET', url);
          const a = document.createElement('a');
          a.href = URL.createObjectURL(blob);
          a.download = li.dataset.nome;
          document.body.append(a);
          a.click();
          a.remove();
          setTimeout(() => URL.revokeObjectURL(a.href), 4000);
        } catch (ex) { avisar(ex.message, 'erro'); }
      });
      li.querySelector('[data-apagar]')?.addEventListener('click', async () => {
        if (!await confirmar('Apagar documento?', `${li.dataset.nome} vai ser apagado da pasta do idoso. Não é possível desfazer.`, 'Apagar', true)) return;
        try {
          await apagar(url);
          avisar('Documento apagado.');
          await desenharLista();
        } catch (ex) { avisar(ex.message, 'erro'); }
      });
    });
  }
  st.atualizar = null;
  await desenharLista();
}

async function secaoMensagens(st) {
  let filtro = '';
  st.alvo.innerHTML = `<section class="painel">
    <div><h2>Mensagens enviadas pelo sistema</h2><p class="suave pequeno" style="margin-top:.25rem">Tudo o que o CPS comunicou sobre ${esc(st.resumo.idoso.nome)}${st.ctx.equipa ? ': ao idoso, à família e à equipa' : ' ao idoso e à família'}.</p></div>
    <div class="filtros" data-filtros role="group" aria-label="Filtrar por destinatário"></div>
    <ul class="linha-tempo" data-lista></ul></section>`;
  const lista = st.alvo.querySelector('[data-lista]');
  const filtros = st.alvo.querySelector('[data-filtros]');
  st.atualizar = async () => {
    const notas = await get(`/api/notificacoes?idosoId=${st.id}`);
    const opcoes = [['', 'Todas'], ['IDOSO', 'Idoso'], ['FAMILIA', 'Família'], ['UTILIZADOR', 'Pedidos']];
    if (st.ctx.equipa) opcoes.push(['ENFERMEIRO', 'Enfermagem'], ['ADMINISTRACAO', 'Administração'], ['SEGURANCA', 'Segurança']);
    filtros.innerHTML = opcoes
      .map(([k, v]) => `<button type="button" class="chip" data-f="${k}" aria-pressed="${filtro === k}">${esc(v)}</button>`).join('');
    filtros.querySelectorAll('[data-f]').forEach((b) => b.addEventListener('click', () => { filtro = b.dataset.f; st.atualizar(); }));
    const vis = notas.filter((n) => !filtro || n.destinatario === filtro);
    lista.innerHTML = vis.length ? vis.map(itemNotificacao).join('')
      : `<li><span class="icone-redondo icone-redondo--neutro">${icone('mensagem')}</span><div><p>Sem mensagens.</p></div></li>`;
  };
  await st.atualizar();
}
