import {
  api, apagar, get, post, put,
} from './api.js';
import {
  ESTADO_ALTA, ESTADO_FOGAO, ESTADO_QUEDA, PAPEL, avisar, cabecalho, confirmar, dataHora, diaLongo, dialogo, esc,
  estadoPill, horaDe, icone, mostrarErro, ocupado, vazio,
} from './ui.js';

const liVazio = (titulo, texto) => `<li><span></span>${vazio(titulo, texto)}<span></span></li>`;

async function mapaIdosos() {
  const todos = await get('/api/idosos?incluirArquivados=true').catch(() => []);
  return Object.fromEntries(todos.map((r) => [r.idoso.id, r.idoso]));
}

function opcoesIdosos(ctx) {
  return ctx.idosos.map((r) => `<option value="${r.idoso.id}">${esc(r.idoso.nome)}${r.idoso.quarto ? ` (${esc(r.idoso.quarto)})` : ''}</option>`).join('');
}

async function abrirDocumento(idosoId, nome) {
  const janela = window.open('', '_blank');
  try {
    const blob = await api('GET', `/api/idosos/${idosoId}/documentos/RELATORIOS/${encodeURIComponent(nome)}?inline=true`);
    const u = URL.createObjectURL(blob);
    if (janela) janela.location = u; else window.location.assign(u);
  } catch (ex) { janela?.close(); avisar(ex.message, 'erro'); }
}

const PASSOS_ALTA = [
  ['AGUARDA_ADMINISTRACAO', 'Validação da administração'],
  ['AGUARDA_ATIVIDADES_PRE_ALTA', 'Atividades pré-alta'],
  ['AGUARDA_ASSINATURA', 'Assinatura do documento'],
  ['CONCLUIDA', 'Arquivado'],
];

export async function vistaAlta(ctx) {
  const u = ctx.utilizador;
  const enf = u.papel === 'ENFERMEIRO';
  const admin = u.papel === 'ADMIN';
  ctx.conteudo.innerHTML = `${cabecalho(admin ? 'Checkout e altas' : 'Alta hospitalar', 'O enfermeiro inicia a alta, o CPS verifica as pendências clínicas e pede a validação da administração. Sem pendências, segue-se a pré-alta, a assinatura do documento e o arquivo do caso.')}
    ${enf ? `<section class="painel"><h2>Iniciar alta</h2>
      <form novalidate class="formulario">
        <div class="mensagem-erro" hidden data-erro></div>
        <label class="campo"><span>Idoso</span><select name="idosoId" required><option value="">Escolha…</option>${opcoesIdosos(ctx)}</select></label>
        <div data-pendencias></div>
        <label class="campo"><span>Nota clínica</span><textarea name="notaClinica" required placeholder="Estado à saída, evolução durante o internamento"></textarea></label>
        <div class="grelha-campos">
          <label class="campo"><span>Receitas</span><textarea name="receitas" placeholder="Medicação a manter em casa"></textarea></label>
          <label class="campo"><span>Recomendações</span><textarea name="recomendacoes" placeholder="Cuidados, consultas de seguimento"></textarea></label>
        </div>
        <div><button class="btn btn--grande" type="submit">${icone('alta')}Pedir validação da alta</button></div>
      </form></section>` : ''}
    <section class="painel"><h2>Processos</h2><ul class="lista" data-lista></ul></section>`;

  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenhar() {
    const [processos, nomes] = await Promise.all([get('/api/altas'), mapaIdosos()]);
    lista.innerHTML = processos.length ? processos.map((p) => {
      const i = nomes[p.idosoId] || {};
      const k = PASSOS_ALTA.findIndex(([e]) => e === p.estado);
      const passos = p.estado === 'SUSPENSA' ? '' : `<ol class="passos passos--mini" style="--n:${PASSOS_ALTA.length}">${PASSOS_ALTA.map(([e, n], j) => `<li data-estado="${j < k || p.estado === 'CONCLUIDA' ? 'feito' : j === k ? 'atual' : ''}"><span>${esc(n)}</span></li>`).join('')}</ol>`;
      let acoes = '';
      if (admin && p.estado === 'AGUARDA_ADMINISTRACAO') acoes = '<button class="btn btn--pequeno" data-validar>Validar</button>';
      if (enf && p.estado === 'AGUARDA_ATIVIDADES_PRE_ALTA') acoes = '<button class="btn btn--pequeno" data-prealta>Atividades concluídas</button>';
      if (enf && p.estado === 'AGUARDA_ASSINATURA') acoes = '<button class="btn btn--pequeno" data-assinar>Assinar documento</button>';
      if (p.documento) acoes += '<button class="btn btn--sec btn--pequeno" data-documento>Ver documento</button>';
      const pend = [...(p.pendenciasClinicas || []), p.pendenciasAdministrativas].filter(Boolean);
      return `<li data-processo="${p.id}" data-idoso="${p.idosoId}" data-doc="${esc(p.documento || '')}">
        <span class="icone-redondo ${p.estado === 'SUSPENSA' ? 'icone-redondo--alerta' : p.estado === 'CONCLUIDA' ? 'icone-redondo--neutro' : 'icone-redondo--atencao'}" style="width:3rem;height:3rem">${icone('alta')}</span>
        <div><p class="titulo">${esc(i.nome || `Idoso #${p.idosoId}`)} ${estadoPill(ESTADO_ALTA[p.estado])}</p>
          <p class="detalhe"><span>Iniciada por ${esc(p.iniciadoPor)}</span><span>${esc(dataHora(p.iniciadoEm))}</span>${p.validadoPor ? `<span>Validada por ${esc(p.validadoPor)}</span>` : ''}${p.assinadoPor ? `<span>Assinada por ${esc(p.assinadoPor)}</span>` : ''}</p>
          ${passos}
          ${pend.length ? `<p class="pequeno aviso-texto"><b>Pendências:</b> ${esc(pend.join('; '))}</p>` : ''}</div>
        <div class="acoes-linha">${acoes}</div></li>`;
    }).join('') : liVazio('Sem processos de alta', enf ? 'Inicie um processo no formulário acima.' : 'Os pedidos dos enfermeiros aparecem aqui.');

    const idDe = (b) => b.closest('[data-processo]').dataset.processo;
    lista.querySelectorAll('[data-validar]').forEach((b) => b.addEventListener('click', () => {
      const { caixa, fechar } = dialogo(`<h2>Validar alta</h2>
        <p class="suave">Indique se existem pendências administrativas (faturação, documentação). Se ficar vazio, a alta avança.</p>
        <form novalidate style="display:grid;gap:1rem"><div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>Pendências administrativas</span><textarea name="pendencias" placeholder="Deixe vazio se não houver"></textarea></label>
          <div class="acoes"><button type="button" class="btn btn--sec" data-fechar>Voltar</button><button class="btn" type="submit">Enviar validação</button></div></form>`);
      const f = caixa.querySelector('form');
      f.addEventListener('submit', async (e) => {
        e.preventDefault();
        try {
          const p = await post(`/api/altas/${idDe(b)}/validacao`, { pendenciasAdministrativas: f.pendencias.value.trim() });
          fechar();
          avisar(p.estado === 'SUSPENSA' ? 'Alta suspensa: o enfermeiro foi avisado das pendências.' : 'Alta validada. O enfermeiro foi avisado.', p.estado === 'SUSPENSA' ? 'erro' : 'ok');
          await desenhar();
        } catch (ex) { mostrarErro(f, ex.message); }
      });
    }));
    lista.querySelectorAll('[data-prealta]').forEach((b) => b.addEventListener('click', async () => {
      await ocupado(b, async () => {
        try { await post(`/api/altas/${idDe(b)}/pre-alta`); avisar('Documento de alta criado. Falta assinar.'); await desenhar(); } catch (ex) { avisar(ex.message, 'erro'); }
      });
    }));
    lista.querySelectorAll('[data-assinar]').forEach((b) => b.addEventListener('click', async () => {
      if (!await confirmar('Assinar o documento de alta?', 'As receitas e recomendações são enviadas ao idoso e à família, e o caso é arquivado.', 'Assinar e arquivar')) return;
      try { await post(`/api/altas/${idDe(b)}/assinatura`); avisar('Alta concluída. O caso foi arquivado.'); await desenhar(); } catch (ex) { avisar(ex.message, 'erro'); }
    }));
    lista.querySelectorAll('[data-documento]').forEach((b) => b.addEventListener('click', () => {
      const li = b.closest('[data-processo]');
      abrirDocumento(li.dataset.idoso, li.dataset.doc);
    }));
  }

  const form = ctx.conteudo.querySelector('form.formulario');
  if (form) {
    const caixaPend = form.querySelector('[data-pendencias]');
    form.idosoId.addEventListener('change', async () => {
      caixaPend.innerHTML = '';
      if (!form.idosoId.value) return;
      const p = await get(`/api/altas/pendencias/${form.idosoId.value}`).catch(() => []);
      caixaPend.innerHTML = p.length
        ? `<div class="alerta-linha alerta-linha--atencao"><span class="icone-redondo icone-redondo--atencao">${icone('aviso')}</span><div><p><b>Pendências clínicas encontradas</b></p><p class="suave pequeno">${esc(p.join('; '))}. Se continuarem por resolver, a alta fica suspensa.</p></div><span></span></div>`
        : '<p class="estado">Sem pendências clínicas</p>';
    });
    form.addEventListener('submit', async (e) => {
      e.preventDefault();
      mostrarErro(form, '');
      if (!form.idosoId.value) return mostrarErro(form, 'Escolha o idoso.');
      if (!form.notaClinica.value.trim()) return mostrarErro(form, 'Escreva a nota clínica.');
      await ocupado(form.querySelector('[type=submit]'), async () => {
        try {
          await post('/api/altas', {
            idosoId: Number(form.idosoId.value), notaClinica: form.notaClinica.value.trim(), receitas: form.receitas.value.trim(), recomendacoes: form.recomendacoes.value.trim(),
          });
          avisar('Pedido de validação enviado à administração.');
          form.reset();
          caixaPend.innerHTML = '';
          await desenhar();
        } catch (ex) { mostrarErro(form, ex.message); }
      });
    });
  }
  await desenhar();
}

export async function vistaTurnos(ctx) {
  const u = ctx.utilizador;
  const admin = u.papel === 'ADMIN';
  const funcionarios = admin ? await get('/api/funcionarios') : [];
  ctx.conteudo.innerHTML = `${cabecalho(admin ? 'Gestão de turnos' : 'Os meus turnos', admin ? `O CPS valida cada proposta (sem sobreposições, no futuro e até ${ctx.parametros.turnoDuracaoMaximaHoras} horas) e avisa o funcionário.` : 'Turnos atribuídos pela administração.')}
    ${admin ? `<section class="painel"><h2>Propor turno</h2>
      <form novalidate class="formulario">
        <div class="mensagem-erro" hidden data-erro></div>
        <div class="grelha-campos">
          <label class="campo"><span>Funcionário</span><select name="funcionarioId" required><option value="">Escolha…</option>${funcionarios.map((f) => `<option value="${f.id}">${esc(f.nome)} (${esc(PAPEL[f.papel])})</option>`).join('')}</select></label>
          <label class="campo"><span>Função</span><input name="funcao" placeholder="Ex.: Enfermagem — piso 2"></label>
          <label class="campo"><span>Início</span><input type="datetime-local" name="inicio" required></label>
          <label class="campo"><span>Fim</span><input type="datetime-local" name="fim" required></label>
        </div>
        <div><button class="btn btn--grande" type="submit">${icone('turno')}Validar e guardar</button></div>
      </form></section>` : ''}
    <section class="painel"><h2>${admin ? 'Turnos atuais' : 'Próximos turnos'}</h2><ul class="lista" data-lista></ul></section>`;

  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenhar() {
    const turnos = (await get('/api/turnos')).filter((t) => new Date(t.fim).getTime() > Date.now());
    lista.innerHTML = turnos.length ? turnos.map((t) => `<li data-turno="${t.id}"><span class="icone-redondo" style="width:3rem;height:3rem">${icone('turno')}</span>
      <div><p class="titulo">${esc(diaLongo(t.inicio))}, ${esc(horaDe(t.inicio))} – ${esc(horaDe(t.fim))}${new Date(t.fim).toDateString() !== new Date(t.inicio).toDateString() ? ' (dia seguinte)' : ''}</p>
        <p class="detalhe">${admin ? `<span><b>${esc(t.funcionarioNome)}</b></span><span>${esc(PAPEL[t.papel])}</span>` : ''}<span>${esc(t.funcao)}</span></p></div>
      <div class="acoes-linha">${admin ? `<button class="btn btn--sec btn--icone" data-remover title="Remover">${icone('lixo')}<span class="vh">Remover turno</span></button>` : ''}</div></li>`).join('')
      : liVazio('Sem turnos marcados');
    lista.querySelectorAll('[data-remover]').forEach((b) => b.addEventListener('click', async () => {
      if (!await confirmar('Remover turno?', 'O funcionário é avisado.', 'Remover', true)) return;
      try { await apagar(`/api/turnos/${b.closest('[data-turno]').dataset.turno}`); avisar('Turno removido.'); await desenhar(); } catch (ex) { avisar(ex.message, 'erro'); }
    }));
  }
  const form = ctx.conteudo.querySelector('form.formulario');
  form?.addEventListener('submit', async (e) => {
    e.preventDefault();
    mostrarErro(form, '');
    if (!form.funcionarioId.value || !form.inicio.value || !form.fim.value) return mostrarErro(form, 'Escolha o funcionário, o início e o fim.');
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        await post('/api/turnos', {
          funcionarioId: Number(form.funcionarioId.value), inicio: `${form.inicio.value}:00`.slice(0, 19), fim: `${form.fim.value}:00`.slice(0, 19), funcao: form.funcao.value.trim(),
        });
        avisar('Turno guardado. O funcionário foi avisado.');
        await desenhar();
      } catch (ex) { mostrarErro(form, ex.message); }
    });
  });
  await desenhar();
}

export async function vistaFogao(ctx) {
  const u = ctx.utilizador;
  const seg = u.papel === 'SEGURANCA' || u.papel === 'ADMIN';
  ctx.conteudo.innerHTML = `${cabecalho('Fogão', `O fogão é desligado automaticamente se for ligado sem utensílio ou se estiver ligado mais de ${ctx.parametros.fogaoMinutos} minutos. O gás e a energia são cortados, soa um alerta e a segurança é chamada.`)}
    <section class="painel"><h2>Ocorrências</h2><ul class="lista" data-lista></ul></section>`;
  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenhar() {
    const [ocorrencias, nomes] = await Promise.all([get('/api/fogao'), mapaIdosos()]);
    lista.innerHTML = ocorrencias.length ? ocorrencias.map((o) => `<li data-ocorrencia="${o.id}"><span class="icone-redondo ${o.estado === 'AGUARDA_SEGURANCA' ? 'icone-redondo--alerta' : o.estado === 'EM_USO' ? 'icone-redondo--atencao' : 'icone-redondo--neutro'}" style="width:3rem;height:3rem">${icone('fogo')}</span>
      <div><p class="titulo">Quarto ${esc(o.quarto || '—')}: ${esc(nomes[o.idosoId]?.nome || '')} ${estadoPill(ESTADO_FOGAO[o.estado])}</p>
        <p class="detalhe"><span>Ligado ${esc(dataHora(o.ligadoEm))}</span>${o.desligadoEm ? `<span>Desligado ${esc(dataHora(o.desligadoEm))}</span>` : ''}${o.motivo ? `<span>${o.motivo === 'SEM_UTENSILIO' ? 'Sem utensílio' : 'Tempo excedido'}</span>` : ''}${o.estabilizadoPor ? `<span>Estabilizado por ${esc(o.estabilizadoPor)}</span>` : ''}</p>
        ${o.nota ? `<p class="pequeno">${esc(o.nota)}</p>` : ''}</div>
      <div class="acoes-linha">${seg && o.estado === 'AGUARDA_SEGURANCA' ? '<button class="btn btn--pequeno" data-estabilizar>Problema estabilizado</button>' : ''}</div></li>`).join('')
      : liVazio('Sem ocorrências', 'Quando o fogão for usado, aparece aqui.');
    lista.querySelectorAll('[data-estabilizar]').forEach((b) => b.addEventListener('click', () => {
      const id = b.closest('[data-ocorrencia]').dataset.ocorrencia;
      const { caixa, fechar } = dialogo(`<h2>Confirmar estabilização</h2>
        <form novalidate style="display:grid;gap:1rem"><div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>O que encontrou no local</span><textarea name="nota"></textarea></label>
          <div class="acoes"><button type="button" class="btn btn--sec" data-fechar>Voltar</button><button class="btn" type="submit">Confirmar</button></div></form>`);
      const f = caixa.querySelector('form');
      f.addEventListener('submit', async (e) => {
        e.preventDefault();
        try { await post(`/api/fogao/${id}/estabilizacao`, { nota: f.nota.value.trim() }); fechar(); avisar('Ocorrência registada como estabilizada.'); await desenhar(); } catch (ex) { mostrarErro(f, ex.message); }
      });
    }));
  }
  await desenhar();
  const polling = setInterval(() => { desenhar().catch(() => {}); }, 5000);
  ctx.aoSair(() => clearInterval(polling));
}

export async function vistaDispositivos(ctx) {
  const opcoes = opcoesIdosos(ctx);
  ctx.conteudo.innerHTML = `${cabecalho('Dispositivos', 'No protótipo não há sensores físicos. Aqui a equipa simula o que cada dispositivo enviaria ao CPS (os dispositivos reais usam o cabeçalho X-Device-Key).')}
    <section class="painel simulador"><h2>${icone('pulso')}Esfigmomanómetro</h2>
      <div class="predefinidos">
        <button type="button" class="chip" data-pre="120,80,70">Saudável 120/80</button>
        <button type="button" class="chip" data-pre="152,96,82">Fora do normal 152/96</button>
        <button type="button" class="chip" data-pre="186,122,98">Grave 186/122</button>
      </div>
      <form class="linha-campos linha-campos--4" novalidate data-tensao>
        <label class="campo"><span>Idoso</span><select name="idosoId">${opcoes}</select></label>
        <label class="campo"><span>Sistólica</span><input name="sistolica" type="number" inputmode="numeric" min="40" max="300" value="128"></label>
        <label class="campo"><span>Diastólica</span><input name="diastolica" type="number" inputmode="numeric" min="20" max="200" value="82"></label>
        <label class="campo"><span>Pulso</span><input name="pulso" type="number" inputmode="numeric" min="20" max="250" value="72"></label>
        <button class="btn" type="submit">${icone('enviar')}Enviar medição</button>
      </form>
      <p class="suave pequeno" data-monitorizacao></p>
    </section>
    <section class="painel simulador"><h2>${icone('queda')}Sensor de movimento e acelerómetro</h2>
      <form class="linha-form" novalidate data-queda>
        <label class="campo"><span>Idoso</span><select name="idosoId">${opcoes}</select></label>
        <button class="btn btn--perigo" type="submit">${icone('queda')}Simular queda</button>
      </form>
      <ul class="lista" data-quedas></ul>
    </section>
    <section class="painel simulador"><h2>${icone('fogo')}Placa de corte de energia e válvula de gás</h2>
      <form class="linha-form" novalidate data-fogao>
        <label class="campo"><span>Idoso</span><select name="idosoId">${opcoes}</select></label>
        <label class="caixa"><input type="checkbox" name="utensilio" checked><span>Utensílio em cima do fogão</span></label>
        <button class="btn" type="submit">${icone('fogo')}Ligar fogão</button>
      </form>
      <ul class="lista" data-fogoes></ul>
    </section>`;
  const c = ctx.conteudo;
  const nomes = Object.fromEntries(ctx.idosos.map((r) => [r.idoso.id, r.idoso.nome]));

  const mon = await get('/api/monitorizacao').catch(() => null);
  if (mon) c.querySelector('[data-monitorizacao]').textContent = `Monitorização contínua: das ${mon.horaInicio}h às ${mon.horaFim}h, a cada ${mon.intervaloMinutos} min. ${mon.simulacao ? 'Leituras simuladas automáticas ligadas.' : 'Leituras simuladas automáticas desligadas (Parâmetros).'}`;

  const ft = c.querySelector('[data-tensao]');
  c.querySelectorAll('[data-pre]').forEach((b) => b.addEventListener('click', () => {
    const [s, d, p] = b.dataset.pre.split(',');
    ft.sistolica.value = s; ft.diastolica.value = d; ft.pulso.value = p;
  }));
  ft.addEventListener('submit', async (e) => {
    e.preventDefault();
    await ocupado(ft.querySelector('[type=submit]'), async () => {
      try {
        const m = await post('/api/tensao-arterial/medicoes', {
          idosoId: Number(ft.idosoId.value), dispositivoId: 'simulador', sistolica: Number(ft.sistolica.value), diastolica: Number(ft.diastolica.value), pulso: ft.pulso.value ? Number(ft.pulso.value) : null,
        });
        const txt = { NORMAL: 'Tensão saudável. O idoso foi notificado.', ALERTA_NAO_GRAVE: 'Tensão fora do normal. Relatório de cuidados enviado ao idoso.', ALERTA_GRAVE: 'Tensão grave. A enfermagem foi alertada e o CPS aguarda o apoio.' };
        avisar(txt[m.classificacao], m.classificacao === 'ALERTA_GRAVE' ? 'erro' : 'ok');
      } catch (ex) { avisar(ex.message, 'erro'); }
    });
  });

  const fq = c.querySelector('[data-queda]');
  fq.addEventListener('submit', async (e) => {
    e.preventDefault();
    try { await post('/api/quedas', { idosoId: Number(fq.idosoId.value), sensorId: 'acelerometro-simulado' }); avisar('Queda simulada. O idoso foi questionado.'); await desenharQuedas(); } catch (ex) { avisar(ex.message, 'erro'); }
  });
  async function desenharQuedas() {
    const quedas = (await get('/api/quedas?estado=AGUARDA_RESPOSTA_IDOSO'));
    const ul = c.querySelector('[data-quedas]');
    ul.innerHTML = quedas.map((q) => `<li data-queda="${q.id}"><span class="icone-redondo icone-redondo--alerta" style="width:3rem;height:3rem">${icone('queda')}</span>
      <div><p class="titulo">${esc(nomes[q.idosoId] || '')} ${estadoPill(ESTADO_QUEDA[q.estado])}</p><p class="detalhe"><span>Detetada ${esc(dataHora(q.detetadoEm))}</span><span>Botão do quarto (simulação):</span></p></div>
      <div class="acoes-linha"><button class="btn btn--sec btn--pequeno" data-r="false">Estou bem</button><button class="btn btn--perigo btn--pequeno" data-r="true">Preciso de ajuda</button></div></li>`).join('');
    ul.querySelectorAll('[data-r]').forEach((b) => b.addEventListener('click', async () => {
      try { await post(`/api/quedas/${b.closest('[data-queda]').dataset.queda}/resposta`, { precisaAjuda: b.dataset.r === 'true' }); avisar(b.dataset.r === 'true' ? 'Enfermagem alertada e incidente registado.' : 'Incidente descartado.'); } catch (ex) { avisar(ex.message, 'erro'); }
      await desenharQuedas();
    }));
  }

  const ff = c.querySelector('[data-fogao]');
  ff.addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const o = await post('/api/fogao/ligado', { idosoId: Number(ff.idosoId.value), utensilio: ff.utensilio.checked });
      avisar(o.estado === 'AGUARDA_SEGURANCA' ? 'Sem utensílio: o fogão foi desligado e a segurança alertada.' : `Fogão ligado. Desliga-se sozinho ao fim de ${ctx.parametros.fogaoMinutos} min.`, o.estado === 'AGUARDA_SEGURANCA' ? 'erro' : 'ok');
      await desenharFogoes();
    } catch (ex) { avisar(ex.message, 'erro'); }
  });
  async function desenharFogoes() {
    const lista = (await get('/api/fogao')).filter((o) => o.estado === 'EM_USO');
    const ul = c.querySelector('[data-fogoes]');
    ul.innerHTML = lista.map((o) => `<li data-ocorrencia="${o.id}"><span class="icone-redondo icone-redondo--atencao" style="width:3rem;height:3rem">${icone('fogo')}</span>
      <div><p class="titulo">Quarto ${esc(o.quarto || '—')}: ${esc(nomes[o.idosoId] || '')}</p><p class="detalhe"><span>Ligado ${esc(dataHora(o.ligadoEm))}</span></p></div>
      <div class="acoes-linha"><button class="btn btn--sec btn--pequeno" data-desligar>Desligar manualmente</button></div></li>`).join('');
    ul.querySelectorAll('[data-desligar]').forEach((b) => b.addEventListener('click', async () => {
      try { await post(`/api/fogao/${b.closest('[data-ocorrencia]').dataset.ocorrencia}/desligado`); avisar('Fogão desligado em segurança.'); } catch (ex) { avisar(ex.message, 'erro'); }
      await desenharFogoes();
    }));
  }
  await Promise.all([desenharQuedas(), desenharFogoes()]);
  const polling = setInterval(() => { desenharQuedas().catch(() => {}); desenharFogoes().catch(() => {}); }, 5000);
  ctx.aoSair(() => clearInterval(polling));
}

const GRUPOS_PARAMETROS = [
  ['Limites da tensão arterial (mmHg)', [
    ['tensaoSistolicaAlta', 'Sistólica alta'], ['tensaoDiastolicaAlta', 'Diastólica alta'], ['tensaoSistolicaBaixa', 'Sistólica baixa'],
    ['tensaoDiastolicaBaixa', 'Diastólica baixa'], ['tensaoSistolicaGrave', 'Sistólica grave (alta)'], ['tensaoDiastolicaGrave', 'Diastólica grave (alta)'],
    ['tensaoSistolicaGraveBaixa', 'Sistólica grave (baixa)']]],
  ['Tempos dos processos', [
    ['respostaQuedaSegundos', 'Resposta à queda (s)'], ['confirmacaoContactoSegundos', 'Confirmação de contacto (s)'],
    ['registoMinutos', 'Inscrição do idoso (min)'], ['fogaoMinutos', 'Fogão ligado até desligar (min)']]],
  ['Monitorização contínua', [
    ['monitorizacaoHoraInicio', 'Começa às (h)'], ['monitorizacaoHoraFim', 'Termina às (h)'], ['monitorizacaoIntervaloMinutos', 'Intervalo (min)']]],
  ['Visitas', [
    ['visitaHoraInicio', 'Abre às (h)'], ['visitaHoraFim', 'Fecha às (h)'], ['visitaDuracaoMaximaMinutos', 'Duração máxima (min)'],
    ['visitaAntecedenciaMinimaHoras', 'Antecedência mínima (h)'], ['visitaMaxDiasAntecedencia', 'Marcar até (dias antes)']]],
  ['Turnos', [['turnoDuracaoMaximaHoras', 'Duração máxima (h)']]],
];

export async function vistaParametros(ctx) {
  const p = await get('/api/parametros');
  ctx.conteudo.innerHTML = `${cabecalho('Parâmetros do sistema', 'Só a administração pode alterar estes valores. A família e os idosos usam a aplicação com estes limites, mas não os podem mudar.')}
    <form novalidate class="formulario" data-parametros>
      <div class="mensagem-erro" hidden data-erro></div>
      ${GRUPOS_PARAMETROS.map(([t, campos]) => `<section class="painel"><h2>${esc(t)}</h2><div class="grelha-campos grelha-campos--3">
        ${campos.map(([k, n]) => `<label class="campo"><span>${esc(n)}</span><input type="number" name="${k}" value="${p[k]}" inputmode="numeric"></label>`).join('')}</div></section>`).join('')}
      <section class="painel"><h2>Simulação</h2>
        <label class="caixa"><input type="checkbox" name="simularDispositivos" ${p.simularDispositivos ? 'checked' : ''}><span>Gerar leituras de tensão simuladas durante a monitorização contínua</span></label></section>
      <div class="acoes"><button class="btn btn--grande" type="submit">Guardar parâmetros</button></div>
    </form>`;
  const form = ctx.conteudo.querySelector('form');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    mostrarErro(form, '');
    const novo = { ...p };
    GRUPOS_PARAMETROS.flatMap(([, c]) => c).forEach(([k]) => { novo[k] = Number(form[k].value); });
    novo.simularDispositivos = form.simularDispositivos.checked;
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        Object.assign(ctx.parametros, await put('/api/parametros', novo));
        avisar('Parâmetros guardados.');
      } catch (ex) { mostrarErro(form, ex.message); }
    });
  });
}

export async function vistaContas(ctx) {
  ctx.conteudo.innerHTML = `${cabecalho('Contas da equipa', 'As contas da equipa só podem ser criadas pela administração. Famílias e idosos criam a sua própria conta.')}
    <div class="duas-colunas">
      <section class="painel"><h2>Equipa</h2><ul class="lista" data-lista></ul></section>
      <section class="painel"><h2>Nova conta</h2>
        <form novalidate class="formulario">
          <div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>Nome</span><input name="nome" required></label>
          <label class="campo"><span>E-mail</span><input name="email" type="email" required></label>
          <label class="campo"><span>Palavra-passe inicial</span><input name="password" type="password" autocomplete="new-password" required><small>Pelo menos 8 caracteres, com letras e números.</small></label>
          <label class="campo"><span>Perfil</span><select name="papel">${['ENFERMEIRO', 'ADMIN', 'TECNICO', 'SEGURANCA'].map((k) => `<option value="${k}">${esc(PAPEL[k])}</option>`).join('')}</select></label>
          <div><button class="btn" type="submit">${icone('mais')}Criar conta</button></div>
        </form></section>
    </div>`;
  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenhar() {
    const equipa = await get('/api/funcionarios');
    lista.innerHTML = equipa.map((f) => `<li><span class="icone-redondo" style="width:3rem;height:3rem">${icone('pessoas')}</span>
      <div><p class="titulo">${esc(f.nome)}</p><p class="detalhe"><span>${esc(PAPEL[f.papel])}</span><span>${esc(f.email)}</span></p></div><span></span></li>`).join('');
  }
  const form = ctx.conteudo.querySelector('form');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    mostrarErro(form, '');
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        await post('/api/funcionarios', {
          nome: form.nome.value.trim(), email: form.email.value.trim(), password: form.password.value, papel: form.papel.value,
        });
        avisar('Conta criada.');
        form.reset();
        await desenhar();
      } catch (ex) { mostrarErro(form, ex.message); }
    });
  });
  await desenhar();
}
