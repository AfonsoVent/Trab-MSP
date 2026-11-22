import {
  apagar, get, post, put,
} from './api.js';
import {
  ESTADO_MANUTENCAO, ESTADO_REFEICAO, ESTADO_VISITA, PRIORIDADE, REFEICOES, RESTRICOES, avisar, cabecalho, clinico,
  confirmar, dataHora, dataLocal, diaLongo, dialogo, esc, estadoPill, horaDe, icone, mostrarErro, ocupado,
  paraInputData, vazio,
} from './ui.js';

const nomeIdoso = (ctx, id) => ctx.idosos.find((r) => r.idoso.id === id)?.idoso.nome || `Idoso #${id}`;

function seletorIdoso(ctx, nome = 'idosoId') {
  if (ctx.idosos.length === 1) {
    const i = ctx.idosos[0].idoso;
    return `<input type="hidden" name="${nome}" value="${i.id}"><p class="campo-fixo"><span>Idoso</span><b>${esc(i.nome)}</b></p>`;
  }
  return `<label class="campo"><span>Idoso</span><select name="${nome}" required>
    <option value="">Escolha…</option>${ctx.idosos.map((r) => `<option value="${r.idoso.id}">${esc(r.idoso.nome)}${r.idoso.quarto ? ` (${esc(r.idoso.quarto)})` : ''}</option>`).join('')}</select></label>`;
}

const semIdosos = (ctx) => (ctx.idosos.length ? '' : `<div class="painel">${vazio('Ainda não acompanha nenhum idoso', 'Inscreva um idoso para poder usar este serviço.')}<div><a class="btn" href="#/inscrever">${icone('mais')}Inscrever idoso</a></div></div>`);

function li(iconeNome, titulo, detalhe, acoes = '', tom = '') {
  return `<li><span class="icone-redondo ${tom ? `icone-redondo--${tom}` : ''}" style="width:3rem;height:3rem">${icone(iconeNome)}</span>
    <div><p class="titulo">${titulo}</p><p class="detalhe">${detalhe}</p></div><div class="acoes-linha">${acoes}</div></li>`;
}

const liVazio = (titulo, texto) => `<li><span></span>${vazio(titulo, texto)}<span></span></li>`;

export async function vistaVisitas(ctx) {
  const u = ctx.utilizador;
  const p = ctx.parametros;
  const familiar = u.papel === 'FAMILIAR';
  const regras = `Visitas das ${p.visitaHoraInicio}h às ${p.visitaHoraFim}h, com pelo menos ${p.visitaAntecedenciaMinimaHoras} h de antecedência, até ${p.visitaMaxDiasAntecedencia} dias antes e com duração máxima de ${p.visitaDuracaoMaximaMinutos} minutos.`;
  const titulo = familiar ? 'Marcar visita' : u.papel === 'IDOSO' ? 'As minhas visitas' : 'Agenda de visitas';
  ctx.conteudo.innerHTML = `${cabecalho(titulo, regras)}
    ${familiar ? semIdosos(ctx) : ''}
    <div class="${familiar && ctx.idosos.length ? 'duas-colunas' : ''}">
      ${familiar && ctx.idosos.length ? `<section class="painel"><h2>Nova visita</h2>
        <form novalidate class="formulario">
          <div class="mensagem-erro" hidden data-erro></div>
          ${seletorIdoso(ctx)}
          <div class="grelha-campos">
            <label class="campo"><span>Dia</span><input type="date" name="dia" required></label>
            <label class="campo"><span>Hora de chegada</span><select name="hora" required></select></label>
            <label class="campo"><span>Duração</span><select name="duracao">${[30, 60, 90, 120, 180, 240].filter((m) => m <= p.visitaDuracaoMaximaMinutos).map((m) => `<option value="${m}" ${m === 60 ? 'selected' : ''}>${m < 60 ? `${m} min` : `${m / 60} h`.replace('.5', ',5')}</option>`).join('')}</select></label>
            <label class="campo"><span>Quem vem</span><input name="visitantes" placeholder="Ex.: João e Ana Silva" value="${esc(u.nome)}"></label>
          </div>
          <p class="suave pequeno">O sistema confirma que pertence à família, valida o horário e avisa a enfermagem.</p>
          <div><button class="btn btn--grande" type="submit">${icone('calendario')}Marcar visita</button></div>
        </form></section>` : ''}
      <section class="painel"><h2>${familiar ? 'As suas visitas' : 'Visitas marcadas'}</h2><ul class="lista" data-lista></ul></section>
    </div>`;

  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenharLista() {
    const visitas = await get('/api/visitas');
    const agora = Date.now();
    const futuras = visitas.filter((v) => new Date(v.fim).getTime() >= agora || v.estado === 'CANCELADA');
    lista.innerHTML = futuras.length ? futuras.map((v) => {
      const podeCancelar = v.estado === 'MARCADA' && (clinico(u) || v.utilizadorId === u.id);
      return `<li data-visita="${v.id}"><span class="icone-redondo ${v.estado === 'CANCELADA' ? 'icone-redondo--neutro' : ''}" style="width:3rem;height:3rem">${icone('calendario')}</span>
        <div><p class="titulo">${esc(diaLongo(v.inicio))}, ${esc(horaDe(v.inicio))} – ${esc(horaDe(v.fim))} ${estadoPill(ESTADO_VISITA[v.estado])}</p>
          <p class="detalhe"><span>${esc(nomeIdoso(ctx, v.idosoId))}</span><span>${esc(v.visitantes)}</span>${clinico(u) ? `<span>Marcada por ${esc(v.nomeUtilizador)}</span>` : ''}</p></div>
        <div class="acoes-linha">${podeCancelar ? '<button class="btn btn--sec btn--pequeno" data-cancelar>Cancelar</button>' : ''}</div></li>`;
    }).join('') : liVazio('Sem visitas marcadas', familiar ? 'Marque a primeira visita no formulário.' : '');
    lista.querySelectorAll('[data-cancelar]').forEach((b) => b.addEventListener('click', async () => {
      if (!await confirmar('Cancelar a visita?', 'A enfermagem é avisada do cancelamento.', 'Cancelar visita', true)) return;
      try {
        await post(`/api/visitas/${b.closest('[data-visita]').dataset.visita}/cancelamento`);
        avisar('Visita cancelada.');
        await desenharLista();
      } catch (ex) { avisar(ex.message, 'erro'); }
    }));
  }
  await desenharLista();

  const form = ctx.conteudo.querySelector('form');
  if (!form) return;
  const hoje = new Date();
  form.dia.min = paraInputData(hoje);
  form.dia.max = paraInputData(new Date(hoje.getTime() + p.visitaMaxDiasAntecedencia * 86400000));
  const amanha = new Date(hoje.getTime() + 86400000);
  form.dia.value = paraInputData(amanha);
  const horas = [];
  for (let h = p.visitaHoraInicio; h < p.visitaHoraFim; h += 1) { horas.push(`${String(h).padStart(2, '0')}:00`, `${String(h).padStart(2, '0')}:30`); }
  form.hora.innerHTML = horas.map((h) => `<option ${h === '15:00' ? 'selected' : ''}>${h}</option>`).join('');
  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    mostrarErro(form, '');
    if (!form.idosoId.value) return mostrarErro(form, 'Escolha o idoso que vai visitar.');
    if (!form.dia.value) return mostrarErro(form, 'Escolha o dia da visita.');
    const corpo = {
      idosoId: Number(form.idosoId.value), inicio: `${form.dia.value}T${form.hora.value}:00`,
      duracaoMinutos: Number(form.duracao.value), visitantes: form.visitantes.value.trim(),
    };
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        const v = await post('/api/visitas', corpo);
        avisar(`Visita marcada para ${diaLongo(v.inicio)}, às ${horaDe(v.inicio)}.`);
        await desenharLista();
      } catch (ex) { mostrarErro(form, ex.message); }
    });
  });
}

export async function vistaMissas(ctx) {
  const u = ctx.utilizador;
  const admin = u.papel === 'ADMIN';
  const podeInscrever = ctx.idosos.length > 0;
  ctx.conteudo.innerHTML = `${cabecalho('Missa', 'Consulte as missas planeadas e reserve lugar. Se houver vagas, pode levar convidados.')}
    ${admin ? `<section class="painel"><h2>Planear missa</h2>
      <form novalidate class="linha-form" data-nova>
        <div class="mensagem-erro" hidden data-erro></div>
        <label class="campo"><span>Data e hora</span><input type="datetime-local" name="dataHora" required></label>
        <label class="campo"><span>Local</span><input name="local" value="Capela da clínica" required></label>
        <label class="campo"><span>Celebrante</span><input name="celebrante"></label>
        <label class="campo"><span>Lugares</span><input type="number" name="capacidade" min="1" max="500" value="30"></label>
        <button class="btn" type="submit">${icone('mais')}Adicionar</button>
      </form></section>` : ''}
    <section class="painel"><h2>Missas planeadas</h2><div class="cartoes" data-lista></div></section>`;

  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenhar() {
    const missas = await get('/api/missas');
    lista.innerHTML = missas.length ? missas.map(({ missa: m, vagas, inscricoes }) => `<article class="cartao" data-missa="${m.id}">
      <div class="cartao__topo"><span class="icone-redondo">${icone('igreja')}</span>
        <div><h3>${esc(diaLongo(m.dataHora))}, ${esc(horaDe(m.dataHora))}</h3><p class="suave">${esc(m.local)}${m.celebrante ? `, ${esc(m.celebrante)}` : ''}</p></div></div>
      <p><span class="estado ${vagas === 0 ? 'estado--alerta' : vagas < 5 ? 'estado--atencao' : ''}">${vagas === 0 ? 'Sem vagas' : `${vagas} ${vagas === 1 ? 'vaga' : 'vagas'} de ${m.capacidade}`}</span></p>
      ${inscricoes.length ? `<ul class="mini-lista">${inscricoes.map((i) => `<li data-inscricao="${i.id}"><span>${esc(nomeIdoso(ctx, i.idosoId))}${i.convidados ? ` + ${i.convidados} ${i.convidados === 1 ? 'convidado' : 'convidados'}` : ''}</span>
        ${clinico(u) || i.utilizadorId === u.id ? '<button class="btn btn--texto btn--pequeno" data-cancelar>Cancelar</button>' : ''}</li>`).join('')}</ul>` : ''}
      <div class="cartao__acoes">
        ${(() => {
    const livres = ctx.idosos.filter((r) => !inscricoes.some((i) => i.idosoId === r.idoso.id));
    if (!podeInscrever || !livres.length) return '';
    return `<form data-inscrever class="linha-form linha-form--compacta">${livres.length > 1 ? `<label class="vh" for="idoso-missa-${m.id}">Idoso</label><select id="idoso-missa-${m.id}" name="idosoId">${livres.map((r) => `<option value="${r.idoso.id}">${esc(r.idoso.nome)}</option>`).join('')}</select>` : `<input type="hidden" name="idosoId" value="${livres[0].idoso.id}">`}
          <button class="btn" type="submit" ${vagas === 0 ? 'disabled' : ''}>${livres.length > 1 || ctx.idosos.length === 1 ? 'Inscrever' : `Inscrever ${esc(livres[0].idoso.nome.split(' ')[0])}`}</button></form>`;
  })()}
        ${admin ? '<button class="btn btn--sec" data-apagar>Cancelar missa</button>' : ''}
      </div></article>`).join('') : vazio('Não há missas planeadas', admin ? 'Planeie uma missa no formulário acima.' : 'Volte a consultar mais tarde.');

    lista.querySelectorAll('[data-inscrever]').forEach((f) => f.addEventListener('submit', async (e) => {
      e.preventDefault();
      const missaId = f.closest('[data-missa]').dataset.missa;
      await ocupado(f.querySelector('[type=submit]'), async () => {
        try {
          const r = await post(`/api/missas/${missaId}/inscricoes`, { idosoId: Number(f.idosoId.value) });
          avisar('Inscrição registada.');
          if (r.perguntarConvidados) await perguntarConvidados(r);
          await desenhar();
        } catch (ex) { avisar(ex.message, 'erro'); await desenhar(); }
      });
    }));
    lista.querySelectorAll('[data-cancelar]').forEach((b) => b.addEventListener('click', async () => {
      try {
        await apagar(`/api/missas/inscricoes/${b.closest('[data-inscricao]').dataset.inscricao}`);
        avisar('Inscrição cancelada.');
        await desenhar();
      } catch (ex) { avisar(ex.message, 'erro'); }
    }));
    lista.querySelectorAll('[data-apagar]').forEach((b) => b.addEventListener('click', async () => {
      if (!await confirmar('Cancelar esta missa?', 'Os inscritos são avisados.', 'Cancelar missa', true)) return;
      try {
        await apagar(`/api/missas/${b.closest('[data-missa]').dataset.missa}`);
        avisar('Missa cancelada.');
        await desenhar();
      } catch (ex) { avisar(ex.message, 'erro'); }
    }));
  }

  function perguntarConvidados(r) {
    return new Promise((resolver) => {
      const { caixa, fechar } = dialogo(`
        <h2>Vai levar convidados?</h2>
        <p class="suave">Ainda há ${r.vagasRestantes} ${r.vagasRestantes === 1 ? 'lugar disponível' : 'lugares disponíveis'} nesta missa.</p>
        <form novalidate style="display:grid;gap:1rem">
          <div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>Número de convidados</span><input type="number" name="quantidade" min="0" max="${r.vagasRestantes}" value="0"></label>
          <div class="acoes"><button type="button" class="btn btn--sec" data-fechar>Sem convidados</button><button class="btn" type="submit">Registar convidados</button></div>
        </form>`, { aoFechar: resolver });
      const form = caixa.querySelector('form');
      form.addEventListener('submit', async (e) => {
        e.preventDefault();
        const n = Number(form.quantidade.value);
        if (!Number.isInteger(n) || n < 0) return mostrarErro(form, 'Indique um número válido.');
        try {
          await put(`/api/missas/inscricoes/${r.inscricao.id}/convidados`, { quantidade: n });
          if (n > 0) avisar(`${n} ${n === 1 ? 'convidado registado' : 'convidados registados'}.`);
          fechar();
        } catch (ex) { mostrarErro(form, ex.message); }
      });
    });
  }

  const nova = ctx.conteudo.querySelector('[data-nova]');
  nova?.addEventListener('submit', async (e) => {
    e.preventDefault();
    mostrarErro(nova, '');
    if (!nova.dataHora.value) return mostrarErro(nova, 'Indique a data e a hora.');
    try {
      await post('/api/missas', {
        dataHora: `${nova.dataHora.value}:00`.slice(0, 19), local: nova.local.value.trim(), celebrante: nova.celebrante.value.trim(), capacidade: Number(nova.capacidade.value),
      });
      avisar('Missa planeada.');
      await desenhar();
    } catch (ex) { mostrarErro(nova, ex.message); }
  });
  await desenhar();
}

export async function vistaJogos(ctx) {
  const u = ctx.utilizador;
  const admin = u.papel === 'ADMIN';
  const pode = ctx.idosos.length > 0;
  ctx.conteudo.innerHTML = `${cabecalho(admin ? 'Catálogo de jogos' : 'Jogos de tabuleiro', 'Requisite um jogo para a sala de convívio. Se não existir, peça que seja adicionado ao catálogo.')}
    ${pode ? `<section class="painel"><h2>Que jogo quer?</h2>
      <form novalidate class="linha-form" data-pedir>
        <div class="mensagem-erro" hidden data-erro></div>
        ${seletorIdoso(ctx)}
        <label class="campo"><span>Nome do jogo</span><input name="nome" list="lista-jogos" required placeholder="Ex.: Xadrez"><datalist id="lista-jogos"></datalist></label>
        <button class="btn" type="submit">${icone('jogo')}Requisitar</button>
      </form></section>` : ''}
    ${admin ? `<section class="painel"><h2>Adicionar ao catálogo</h2>
      <form novalidate class="linha-form" data-adicionar><div class="mensagem-erro" hidden data-erro></div>
        <label class="campo"><span>Nome</span><input name="nome" required></label>
        <button class="btn" type="submit">${icone('mais')}Adicionar</button></form></section>` : ''}
    <section class="painel"><h2>Catálogo</h2><ul class="lista" data-catalogo></ul></section>
    <section class="painel"><h2>${admin ? 'Pedidos para adicionar ao catálogo' : 'Os seus pedidos de novos jogos'}</h2><ul class="lista" data-desejos></ul></section>`;

  const formPedir = ctx.conteudo.querySelector('[data-pedir]');
  const idosoEscolhido = () => Number(formPedir?.idosoId.value || ctx.idosos[0]?.idoso.id);

  async function requisitar(corpo, botao) {
    await ocupado(botao, async () => {
      try {
        const r = await post('/api/jogos/requisicoes', corpo);
        if (r.resultado === 'RESERVADO') {
          avisar(r.mensagem);
        } else if (await confirmar('Jogo não encontrado', r.mensagem, 'Pedir para adicionar')) {
          await post('/api/jogos/desejos', { idosoId: corpo.idosoId, nome: r.nome });
          avisar('Pedido registado. A administração foi avisada.');
        }
        formPedir?.reset();
      } catch (ex) { avisar(ex.message, 'erro'); }
      await desenhar();
    });
  }

  async function desenhar() {
    const [jogos, desejos] = await Promise.all([get('/api/jogos'), get('/api/jogos/desejos')]);
    const dl = ctx.conteudo.querySelector('#lista-jogos');
    if (dl) dl.innerHTML = jogos.map((j) => `<option value="${esc(j.nome)}">`).join('');
    const cat = ctx.conteudo.querySelector('[data-catalogo]');
    cat.innerHTML = jogos.length ? jogos.map((j) => {
      const livre = j.estado === 'DISPONIVEL';
      const meu = j.utilizadorId === u.id;
      let acoes = '';
      if (livre && pode) acoes += '<button class="btn btn--sec btn--pequeno" data-requisitar>Requisitar</button>';
      if (!livre && (meu || u.papel !== 'FAMILIAR' && u.papel !== 'IDOSO')) acoes += '<button class="btn btn--sec btn--pequeno" data-devolver>Devolver</button>';
      if (admin && livre) acoes += `<button class="btn btn--sec btn--icone" data-remover title="Remover">${icone('lixo')}<span class="vh">Remover ${esc(j.nome)}</span></button>`;
      return `<li data-jogo="${j.id}"><span class="icone-redondo ${livre ? '' : 'icone-redondo--neutro'}" style="width:3rem;height:3rem">${icone('jogo')}</span>
        <div><p class="titulo">${esc(j.nome)} <span class="estado ${livre ? '' : 'estado--atencao'}">${livre ? 'Disponível' : 'Em uso'}</span></p>
          <p class="detalhe">${!livre && j.idosoId ? `<span>Com ${esc(nomeIdoso(ctx, j.idosoId))}</span><span>desde ${esc(dataHora(j.requisitadoEm))}</span>` : ''}</p></div>
        <div class="acoes-linha">${acoes}</div></li>`;
    }).join('') : liVazio('O catálogo está vazio');
    cat.querySelectorAll('[data-requisitar]').forEach((b) => b.addEventListener('click', () => requisitar({ idosoId: idosoEscolhido(), jogoId: Number(b.closest('[data-jogo]').dataset.jogo) }, b)));
    cat.querySelectorAll('[data-devolver]').forEach((b) => b.addEventListener('click', async () => {
      try { await post(`/api/jogos/${b.closest('[data-jogo]').dataset.jogo}/devolucao`); avisar('Jogo devolvido.'); await desenhar(); } catch (ex) { avisar(ex.message, 'erro'); }
    }));
    cat.querySelectorAll('[data-remover]').forEach((b) => b.addEventListener('click', async () => {
      try { await apagar(`/api/jogos/${b.closest('[data-jogo]').dataset.jogo}`); avisar('Jogo removido do catálogo.'); await desenhar(); } catch (ex) { avisar(ex.message, 'erro'); }
    }));
    const des = ctx.conteudo.querySelector('[data-desejos]');
    des.innerHTML = desejos.length ? desejos.slice().reverse().map((d) => li('jogo', `${esc(d.nome)} <span class="estado ${d.estado === 'PENDENTE' ? 'estado--atencao' : ''}">${d.estado === 'PENDENTE' ? 'Pendente' : 'Adicionado'}</span>`,
      `<span>Pedido por ${esc(d.utilizadorNome)}</span><span>${esc(dataHora(d.criadoEm))}</span>`,
      admin && d.estado === 'PENDENTE' ? `<button class="btn btn--pequeno" data-aceitar="${esc(d.nome)}">Adicionar ao catálogo</button>` : '')).join('')
      : liVazio('Sem pedidos');
    des.querySelectorAll('[data-aceitar]').forEach((b) => b.addEventListener('click', async () => {
      try { await post('/api/jogos', { nome: b.dataset.aceitar }); avisar('Jogo adicionado. Quem o pediu foi avisado.'); await desenhar(); } catch (ex) { avisar(ex.message, 'erro'); }
    }));
  }

  formPedir?.addEventListener('submit', (e) => {
    e.preventDefault();
    mostrarErro(formPedir, '');
    if (!formPedir.idosoId.value) return mostrarErro(formPedir, 'Escolha o idoso.');
    if (!formPedir.nome.value.trim()) return mostrarErro(formPedir, 'Escreva o nome do jogo.');
    requisitar({ idosoId: idosoEscolhido(), nome: formPedir.nome.value.trim() }, formPedir.querySelector('[type=submit]'));
  });
  const formAdd = ctx.conteudo.querySelector('[data-adicionar]');
  formAdd?.addEventListener('submit', async (e) => {
    e.preventDefault();
    try { await post('/api/jogos', { nome: formAdd.nome.value.trim() }); formAdd.reset(); avisar('Jogo adicionado.'); await desenhar(); } catch (ex) { mostrarErro(formAdd, ex.message); }
  });
  await desenhar();
}

export async function vistaRefeicoes(ctx) {
  const u = ctx.utilizador;
  const decide = clinico(u);
  const pode = ctx.idosos.length > 0;
  const hoje = new Date();
  const amanha = paraInputData(new Date(hoje.getTime() + 86400000));
  ctx.conteudo.innerHTML = `${cabecalho('Refeições especiais', decide ? 'Pedidos de dieta especial à espera de validação da enfermagem. Depois de aprovado, o refeitório é informado.' : 'Peça uma refeição adaptada (restrições ou alergias). A enfermagem valida o pedido antes de o enviar ao refeitório.')}
    ${!decide ? semIdosos(ctx) : ''}
    ${pode ? `<section class="painel"><h2>Novo pedido</h2>
      <form novalidate class="formulario">
        <div class="mensagem-erro" hidden data-erro></div>
        ${seletorIdoso(ctx)}
        <fieldset><legend>Restrições alimentares</legend><div class="caixas">${Object.entries(RESTRICOES).map(([k, v]) => `<label class="caixa"><input type="checkbox" name="restricoes" value="${k}"><span>${esc(v)}</span></label>`).join('')}</div></fieldset>
        <fieldset><legend>Refeições</legend><div class="caixas">${Object.entries(REFEICOES).map(([k, v]) => `<label class="caixa"><input type="checkbox" name="refeicoes" value="${k}" ${k === 'ALMOCO' || k === 'JANTAR' ? 'checked' : ''}><span>${esc(v)}</span></label>`).join('')}</div></fieldset>
        <div class="grelha-campos">
          <label class="campo"><span>Alergias</span><input name="alergias" placeholder="Ex.: marisco, frutos secos"></label>
          <label class="campo"><span>Observações</span><input name="observacoes" placeholder="Ex.: prefere sopa ao jantar"></label>
          <label class="campo"><span>A partir de</span><input type="date" name="dataInicio" value="${amanha}" min="${paraInputData(hoje)}"></label>
          <label class="campo"><span>Até</span><input type="date" name="dataFim" value="${amanha}" min="${paraInputData(hoje)}"></label>
        </div>
        <div><button class="btn btn--grande" type="submit">${icone('refeicao')}Enviar pedido</button></div>
      </form></section>` : ''}
    <section class="painel"><h2>${decide ? 'Pedidos' : 'Os seus pedidos'}</h2><ul class="lista" data-lista></ul></section>`;

  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenhar() {
    const pedidos = await get('/api/refeicoes');
    lista.innerHTML = pedidos.length ? pedidos.map((p) => `<li data-pedido="${p.id}"><span class="icone-redondo ${p.estado === 'AGUARDA_ENFERMEIRO' ? 'icone-redondo--atencao' : p.estado === 'REJEITADO' ? 'icone-redondo--neutro' : ''}" style="width:3rem;height:3rem">${icone('refeicao')}</span>
      <div><p class="titulo">${esc(nomeIdoso(ctx, p.idosoId))} ${estadoPill(ESTADO_REFEICAO[p.estado])}</p>
        <p class="detalhe"><span>${esc([...p.restricoes.map((r) => RESTRICOES[r]), p.alergias ? `alergia: ${p.alergias}` : ''].filter(Boolean).join(', '))}</span>
          <span>${esc(p.refeicoes.map((r) => REFEICOES[r]).join(', '))}</span><span>${esc(dataLocal(p.dataInicio))} a ${esc(dataLocal(p.dataFim))}</span>
          <span>Pedido por ${esc(p.utilizadorNome)}</span></p>
        ${p.observacoes ? `<p class="pequeno">${esc(p.observacoes)}</p>` : ''}
        ${p.motivo ? `<p class="pequeno"><b>Motivo:</b> ${esc(p.motivo)}</p>` : ''}
        ${p.decididoPor ? `<p class="pequeno suave">Decidido por ${esc(p.decididoPor)}, ${esc(dataHora(p.decididoEm))}</p>` : ''}</div>
      <div class="acoes-linha">${decide && p.estado === 'AGUARDA_ENFERMEIRO' ? '<button class="btn btn--pequeno" data-aprovar>Aprovar</button><button class="btn btn--sec btn--pequeno" data-rejeitar>Rejeitar</button>' : ''}</div></li>`).join('')
      : liVazio('Sem pedidos de refeição especial');
    lista.querySelectorAll('[data-aprovar]').forEach((b) => b.addEventListener('click', async () => {
      try { await post(`/api/refeicoes/${b.closest('[data-pedido]').dataset.pedido}/decisao`, { aprovado: true }); avisar('Pedido aprovado. O refeitório foi informado.'); await desenhar(); } catch (ex) { avisar(ex.message, 'erro'); }
    }));
    lista.querySelectorAll('[data-rejeitar]').forEach((b) => b.addEventListener('click', () => {
      const id = b.closest('[data-pedido]').dataset.pedido;
      const { caixa, fechar } = dialogo(`<h2>Rejeitar pedido</h2>
        <form novalidate style="display:grid;gap:1rem"><div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>Motivo</span><textarea name="motivo" required placeholder="Explique à família porque não pode ser aprovado"></textarea></label>
          <div class="acoes"><button type="button" class="btn btn--sec" data-fechar>Voltar</button><button class="btn btn--perigo" type="submit">Rejeitar</button></div></form>`);
      const f = caixa.querySelector('form');
      f.addEventListener('submit', async (e) => {
        e.preventDefault();
        if (!f.motivo.value.trim()) return mostrarErro(f, 'Indique o motivo.');
        try { await post(`/api/refeicoes/${id}/decisao`, { aprovado: false, motivo: f.motivo.value.trim() }); fechar(); avisar('Pedido rejeitado. Quem pediu foi avisado.'); await desenhar(); } catch (ex) { mostrarErro(f, ex.message); }
      });
    }));
  }

  const form = ctx.conteudo.querySelector('form.formulario');
  form?.addEventListener('submit', async (e) => {
    e.preventDefault();
    mostrarErro(form, '');
    const marcados = (n) => [...form.querySelectorAll(`[name=${n}]:checked`)].map((c) => c.value);
    const corpo = {
      idosoId: Number(form.idosoId.value), restricoes: marcados('restricoes'), refeicoes: marcados('refeicoes'),
      alergias: form.alergias.value.trim(), observacoes: form.observacoes.value.trim(), dataInicio: form.dataInicio.value, dataFim: form.dataFim.value,
    };
    if (!corpo.idosoId) return mostrarErro(form, 'Escolha o idoso.');
    if (!corpo.restricoes.length && !corpo.alergias) return mostrarErro(form, 'Indique pelo menos uma restrição alimentar ou alergia.');
    if (!corpo.refeicoes.length) return mostrarErro(form, 'Escolha as refeições a que se aplica.');
    if (!corpo.dataInicio || !corpo.dataFim || corpo.dataFim < corpo.dataInicio) return mostrarErro(form, 'Confirme o período do pedido.');
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        await post('/api/refeicoes', corpo);
        avisar('Pedido enviado. A enfermagem vai validá-lo.');
        form.reset();
        await desenhar();
      } catch (ex) { mostrarErro(form, ex.message); }
    });
  });
  await desenhar();
}

export async function vistaManutencao(ctx) {
  const u = ctx.utilizador;
  const trata = u.papel === 'TECNICO' || u.papel === 'ADMIN';
  const quartos = [...new Set(ctx.idosos.map((r) => r.idoso.quarto).filter(Boolean))];
  ctx.conteudo.innerHTML = `${cabecalho(trata ? 'Pedidos de manutenção' : 'Pedido de manutenção', trata ? 'Pedidos enviados pelos utilizadores e pela equipa. Marque-os como resolvidos ou inválidos.' : 'Avise de uma avaria. O técnico de manutenção é notificado e recebe o pedido.')}
    <div class="${trata ? '' : 'duas-colunas'}">
      ${u.papel !== 'TECNICO' ? `<section class="painel"><h2>Novo pedido</h2>
        <form novalidate class="formulario">
          <div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>Local</span><input name="local" list="lista-quartos" required placeholder="Ex.: Quarto Q204"><datalist id="lista-quartos">${quartos.map((q) => `<option value="Quarto ${esc(q)}">`).join('')}</datalist></label>
          <label class="campo"><span>O que se passa</span><textarea name="descricao" required placeholder="Descreva a avaria"></textarea></label>
          <fieldset><legend>Prioridade</legend><div class="caixas">${Object.entries(PRIORIDADE).map(([k, v]) => `<label class="caixa"><input type="radio" name="prioridade" value="${k}" ${k === 'MEDIA' ? 'checked' : ''}><span>${esc(v)}</span></label>`).join('')}</div></fieldset>
          <div><button class="btn btn--grande" type="submit">${icone('chave')}Enviar pedido</button></div>
        </form></section>` : ''}
      <section class="painel"><h2>${trata ? 'Todos os pedidos' : 'Os seus pedidos'}</h2><ul class="lista" data-lista></ul></section>
    </div>`;
  const lista = ctx.conteudo.querySelector('[data-lista]');
  async function desenhar() {
    const pedidos = await get('/api/manutencao');
    lista.innerHTML = pedidos.length ? pedidos.map((p) => `<li data-pedido="${p.id}"><span class="icone-redondo ${p.estado === 'AGUARDA_TECNICO' ? (p.prioridade === 'ALTA' ? 'icone-redondo--alerta' : 'icone-redondo--atencao') : 'icone-redondo--neutro'}" style="width:3rem;height:3rem">${icone('chave')}</span>
      <div><p class="titulo">${esc(p.local)} ${estadoPill(ESTADO_MANUTENCAO[p.estado])}</p>
        <p>${esc(p.descricao)}</p>
        <p class="detalhe"><span>Prioridade ${esc(PRIORIDADE[p.prioridade].toLowerCase())}</span><span>${esc(p.autorNome)}</span><span>${esc(dataHora(p.criadoEm))}</span>${p.tecnico ? `<span>Tratado por ${esc(p.tecnico)}</span>` : ''}</p>
        ${p.nota ? `<p class="pequeno"><b>Nota:</b> ${esc(p.nota)}</p>` : ''}</div>
      <div class="acoes-linha">${trata && p.estado === 'AGUARDA_TECNICO' ? '<button class="btn btn--pequeno" data-resolver>Resolvido</button><button class="btn btn--sec btn--pequeno" data-invalidar>Inválido</button>' : ''}</div></li>`).join('')
      : liVazio('Sem pedidos de manutenção');
    lista.querySelectorAll('[data-resolver],[data-invalidar]').forEach((b) => b.addEventListener('click', () => {
      const resolvido = b.hasAttribute('data-resolver');
      const id = b.closest('[data-pedido]').dataset.pedido;
      const { caixa, fechar } = dialogo(`<h2>${resolvido ? 'Marcar como resolvido' : 'Cancelar pedido inválido'}</h2>
        <form novalidate style="display:grid;gap:1rem"><div class="mensagem-erro" hidden data-erro></div>
          <label class="campo"><span>${resolvido ? 'O que foi feito (opcional)' : 'Motivo'}</span><textarea name="nota" ${resolvido ? '' : 'required'}></textarea></label>
          <div class="acoes"><button type="button" class="btn btn--sec" data-fechar>Voltar</button><button class="btn" type="submit">Confirmar</button></div></form>`);
      const f = caixa.querySelector('form');
      f.addEventListener('submit', async (e) => {
        e.preventDefault();
        if (!resolvido && !f.nota.value.trim()) return mostrarErro(f, 'Explique porque é que o pedido é inválido.');
        try { await post(`/api/manutencao/${id}/tratamento`, { resolvido, nota: f.nota.value.trim() }); fechar(); avisar('Pedido atualizado. Quem o fez foi avisado.'); await desenhar(); } catch (ex) { mostrarErro(f, ex.message); }
      });
    }));
  }
  const form = ctx.conteudo.querySelector('form.formulario');
  form?.addEventListener('submit', async (e) => {
    e.preventDefault();
    mostrarErro(form, '');
    if (!form.local.value.trim()) return mostrarErro(form, 'Indique o local.');
    if (form.descricao.value.trim().length < 5) return mostrarErro(form, 'Descreva o problema.');
    await ocupado(form.querySelector('[type=submit]'), async () => {
      try {
        await post('/api/manutencao', { local: form.local.value.trim(), descricao: form.descricao.value.trim(), prioridade: form.prioridade.value });
        avisar('Pedido enviado. O técnico foi notificado.');
        form.reset();
        await desenhar();
      } catch (ex) { mostrarErro(form, ex.message); }
    });
  });
  await desenhar();
}
