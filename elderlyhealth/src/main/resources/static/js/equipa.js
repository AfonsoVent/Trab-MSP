import { get } from './api.js';
import {
  CLASSIFICACAO, DESTINATARIO, ESTADO_ALTA, anelContagem, dataHora, esc, estadoPill, haQuanto, horaDe, icone, idade,
} from './ui.js';
import { abrirApoioTensao, abrirRegistoAtendimento } from './idoso.js';

export async function vistaEquipa(ctx) {
  const main = ctx.conteudo;
  const admin = ctx.utilizador.papel === 'ADMIN';
  const espera = ctx.parametros?.respostaQuedaSegundos || 60;
  main.innerHTML = `
    <div class="cabecalho-pagina">
      <div><h1>${admin ? 'Painel geral' : 'Painel de enfermagem'}</h1><div class="resumo-numeros" data-numeros style="margin-top:.6rem"></div></div>
      <a class="btn btn--sec" href="#/inscrever">${icone('mais')}Inscrever idoso</a>
    </div>
    <section class="painel"><h2>Precisa de atenção</h2><div data-alertas></div></section>
    <div class="duas-colunas">
      <section class="painel"><div class="painel__topo"><h2>Visitas de hoje</h2><a href="#/visitas">Ver agenda</a></div><ul class="lista" data-visitas></ul></section>
      <section class="painel"><div class="painel__topo"><h2>Processos de alta</h2><a href="#/alta">Abrir</a></div><ul class="lista" data-altas></ul></section>
    </div>
    <section class="painel"><h2>Idosos internados</h2><div class="tabela-wrap" data-idosos></div></section>
    <section class="painel"><div class="painel__topo"><h2>Mensagens para ${admin ? 'a administração' : 'a enfermagem'}</h2></div><ul class="linha-tempo" data-mensagens></ul></section>`;

  const st = {};
  const alvo = (k) => main.querySelector(`[data-${k}]`);

  async function carregar() {
    const [idosos, quedas, tensao, refeicoes, visitas, altas, fogao, mensagens] = await Promise.all([
      get('/api/idosos'), get('/api/quedas'), get('/api/tensao-arterial/alertas'), get('/api/refeicoes'),
      get('/api/visitas'), get('/api/altas'), get('/api/fogao'),
      get(`/api/notificacoes?destinatario=${admin ? 'ADMINISTRACAO' : 'ENFERMEIRO'}`),
    ]);
    Object.assign(st, {
      idosos, quedas, tensao, refeicoes, visitas, altas, fogao, mensagens,
    });
  }

  function desenhar() {
    const nomes = Object.fromEntries(st.idosos.map((r) => [r.idoso.id, r.idoso]));
    const espera1 = st.quedas.filter((q) => q.estado === 'AGUARDA_RESPOSTA_IDOSO');
    const incidentes = st.quedas.filter((q) => q.estado === 'INCIDENTE_REGISTADO');
    const refeicoes = st.refeicoes.filter((r) => r.estado === 'AGUARDA_ENFERMEIRO');
    const fogao = st.fogao.filter((o) => o.estado === 'AGUARDA_SEGURANCA');

    alvo('numeros').innerHTML = `
      <span><b>${st.idosos.length}</b>${st.idosos.length === 1 ? 'idoso internado' : 'idosos internados'}</span>
      <span><b>${incidentes.length + espera1.length}</b>${incidentes.length + espera1.length === 1 ? 'alerta de queda' : 'alertas de queda'}</span>
      <span><b>${st.tensao.length}</b>à espera de apoio (tensão)</span>
      <span><b>${refeicoes.length}</b>${refeicoes.length === 1 ? 'refeição por aprovar' : 'refeições por aprovar'}</span>`;

    const linhas = [];
    espera1.forEach((q) => {
      const i = nomes[q.idosoId] || {};
      const restante = Math.max(0, Math.ceil(espera - (Date.now() - new Date(q.detetadoEm).getTime()) / 1000));
      linhas.push(`<div class="alerta-linha" data-detetado="${esc(q.detetadoEm)}">
        <div data-anel>${anelContagem(restante, espera)}</div>
        <div><p class="titulo"><b>Possível queda: ${esc(i.nome)}</b></p>
          <p class="suave pequeno">Quarto ${esc(q.quarto || '—')}. À espera da resposta do idoso; se não responder, o alerta passa para a enfermagem.</p></div>
        <a class="btn btn--sec" href="#/idoso/${q.idosoId}">Abrir ficha</a></div>`);
    });
    incidentes.forEach((q) => {
      const i = nomes[q.idosoId] || {};
      linhas.push(`<div class="alerta-linha" data-queda="${q.id}">
        <span class="icone-redondo icone-redondo--alerta">${icone('queda')}</span>
        <div><p><b>Queda: ${esc(i.nome)}, quarto ${esc(q.quarto || '—')}</b></p>
          <p class="suave pequeno">Incidente registado ${esc(haQuanto(q.registadoEm))}, ${q.escaladoPorTimeout ? 'sem resposta do idoso' : 'o idoso pediu ajuda'}. Info médica: ${esc(i.informacaoMedica || '—')}</p></div>
        <button class="btn" data-atendimento>Registar atendimento</button></div>`);
    });
    st.tensao.forEach((m) => {
      const i = nomes[m.idosoId] || {};
      linhas.push(`<div class="alerta-linha" data-medicao="${m.id}">
        <span class="icone-redondo icone-redondo--alerta">${icone('pulso')}</span>
        <div><p><b>Tensão ${m.sistolica}/${m.diastolica}: ${esc(i.nome)}</b></p>
          <p class="suave pequeno">Quarto ${esc(i.quarto || '—')}, medição ${esc(haQuanto(m.medidoEm))}. O CPS aguarda o registo do apoio.</p></div>
        <button class="btn" data-apoio>Registar apoio</button></div>`);
    });
    fogao.forEach((o) => {
      const i = nomes[o.idosoId] || {};
      linhas.push(`<div class="alerta-linha alerta-linha--atencao">
        <span class="icone-redondo icone-redondo--atencao">${icone('fogo')}</span>
        <div><p><b>Fogão cortado: ${esc(i.nome || '')}, quarto ${esc(o.quarto || '—')}</b></p>
          <p class="suave pequeno">${o.motivo === 'SEM_UTENSILIO' ? 'Ligado sem utensílio' : 'Tempo máximo excedido'}, ${esc(haQuanto(o.desligadoEm))}. A segurança foi alertada.</p></div>
        <a class="btn btn--sec" href="#/fogao">Ver</a></div>`);
    });
    if (refeicoes.length) {
      linhas.push(`<div class="alerta-linha alerta-linha--atencao">
        <span class="icone-redondo icone-redondo--atencao">${icone('refeicao')}</span>
        <div><p><b>${refeicoes.length} ${refeicoes.length === 1 ? 'pedido de refeição especial' : 'pedidos de refeição especial'}</b></p>
          <p class="suave pequeno">${esc(refeicoes.map((r) => nomes[r.idosoId]?.nome).filter(Boolean).join(', '))}</p></div>
        <a class="btn btn--sec" href="#/refeicoes">Decidir</a></div>`);
    }
    alvo('alertas').innerHTML = linhas.join('')
      || '<div class="vazio" style="padding-top:0"><b>Sem alertas ativos</b><p>Os alertas novos aparecem aqui automaticamente.</p></div>';
    alvo('alertas').querySelectorAll('[data-atendimento]').forEach((b) => b.addEventListener('click', () => {
      const q = st.quedas.find((x) => x.id === Number(b.closest('[data-queda]').dataset.queda));
      abrirRegistoAtendimento(q, ctx, nomes[q.idosoId], async () => { await carregar(); desenhar(); });
    }));
    alvo('alertas').querySelectorAll('[data-apoio]').forEach((b) => b.addEventListener('click', () => {
      const m = st.tensao.find((x) => x.id === Number(b.closest('[data-medicao]').dataset.medicao));
      abrirApoioTensao(m, ctx, nomes[m.idosoId], async () => { await carregar(); desenhar(); });
    }));

    const hoje = new Date().toDateString();
    const visitasHoje = st.visitas.filter((v) => v.estado === 'MARCADA' && new Date(v.inicio).toDateString() === hoje);
    alvo('visitas').innerHTML = visitasHoje.length ? visitasHoje.map((v) => `<li>
      <span class="icone-redondo" style="width:3rem;height:3rem">${icone('calendario')}</span>
      <div><p class="titulo">${esc(horaDe(v.inicio))} – ${esc(horaDe(v.fim))}: ${esc(nomes[v.idosoId]?.nome || '')}</p>
        <p class="detalhe"><span>${esc(v.visitantes)}</span><span>Quarto ${esc(nomes[v.idosoId]?.quarto || '—')}</span></p></div><span></span></li>`).join('')
      : '<li><span></span><div class="vazio" style="padding:0"><b>Sem visitas hoje</b></div><span></span></li>';

    const abertas = st.altas.filter((a) => a.estado !== 'CONCLUIDA').slice(0, 5);
    alvo('altas').innerHTML = abertas.length ? abertas.map((a) => `<li>
      <span class="icone-redondo" style="width:3rem;height:3rem">${icone('alta')}</span>
      <div><p class="titulo">${esc(nomes[a.idosoId]?.nome || `Idoso #${a.idosoId}`)}</p>
        <p class="detalhe">${estadoPill(ESTADO_ALTA[a.estado])}<span>${esc(dataHora(a.atualizadoEm))}</span></p></div><span></span></li>`).join('')
      : '<li><span></span><div class="vazio" style="padding:0"><b>Sem processos de alta em curso</b></div><span></span></li>';

    alvo('idosos').innerHTML = st.idosos.length ? `<table>
      <thead><tr><th>Nome</th><th>Quarto</th><th>Idade</th><th>Última tensão</th><th>Alertas</th><th>Contactos</th></tr></thead>
      <tbody>${st.idosos.map((r) => {
        const t = r.ultimaMedicao;
        return `<tr class="linha-clicavel" data-ir="${r.idoso.id}">
          <td><a href="#/idoso/${r.idoso.id}"><b>${esc(r.idoso.nome)}</b></a></td>
          <td>${esc(r.idoso.quarto || '—')}</td>
          <td class="num">${idade(r.idoso.dataNascimento) ?? '—'}</td>
          <td>${t ? `<span class="num"><b>${t.sistolica}/${t.diastolica}</b></span> ${estadoPill(CLASSIFICACAO[t.classificacao])}` : '<span class="suave">—</span>'}</td>
          <td>${r.quedasAtivas ? `<span class="estado estado--alerta">${r.quedasAtivas} queda</span>` : '<span class="suave">—</span>'}</td>
          <td class="num">${r.contactosFamiliares}</td></tr>`;
      }).join('')}</tbody></table>`
      : '<div class="vazio"><b>Ainda não há idosos inscritos</b><a class="btn" href="#/inscrever">Inscrever idoso</a></div>';
    alvo('idosos').querySelectorAll('[data-ir]').forEach((tr) => tr.addEventListener('click', (e) => {
      if (e.target.closest('a')) return;
      location.hash = `#/idoso/${tr.dataset.ir}`;
    }));

    alvo('mensagens').innerHTML = st.mensagens.length ? st.mensagens.slice(0, 8).map((n) => `<li>
      <span class="icone-redondo ${/URGENTE|QUEDA/.test(n.mensagem) ? 'icone-redondo--alerta' : ''}">${icone(n.referencia?.startsWith('QUEDA') ? 'queda' : n.referencia?.startsWith('TENSAO') ? 'pulso' : 'mensagem')}</span>
      <div><p>${esc(n.mensagem)}</p><p><time>${esc(dataHora(n.criadaEm))}</time><span class="para">, ${esc((DESTINATARIO[n.destinatario] || '').toLowerCase())}</span></p></div></li>`).join('')
      : `<li><span class="icone-redondo icone-redondo--neutro">${icone('mensagem')}</span><div><p>Sem mensagens.</p></div></li>`;
  }

  await carregar();
  desenhar();
  const polling = setInterval(async () => { try { await carregar(); desenhar(); } catch { } }, 5000);
  const relogio = setInterval(() => {
    main.querySelectorAll('[data-detetado]').forEach((el) => {
      const r = Math.max(0, Math.ceil(espera - (Date.now() - new Date(el.dataset.detetado).getTime()) / 1000));
      el.querySelector('[data-anel]').innerHTML = anelContagem(r, espera);
    });
  }, 1000);
  ctx.aoSair(() => { clearInterval(polling); clearInterval(relogio); });
}
