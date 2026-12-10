import { act, cleanup, fireEvent, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { afterEach, describe, expect, it } from 'vitest';
import { MENSAGEM_SERVIDOR_INACESSIVEL } from '../../api/erros';
import type { Operacao } from '../../api/operacoes';
import {
  CONFIRMADA, PENDENTE, responderOperacao, restaurarRelogio, simularOperacao, simularRelogio,
} from '../../testes/operacoes';
import { renderizarAplicacao } from '../../testes/renderizarAplicacao';
import { responderProblema, servidor } from '../../testes/servidor';

type Acompanhamento = Operacao['acompanhamento'];
type Resposta = () => Response | Promise<Response>;

const acompanhada = (situacao: Acompanhamento['situacao'], ultimaTentativaEm: string | null): Operacao =>
  ({ ...PENDENTE, acompanhamento: { situacao, ultimaTentativaEm } });

const COM_FALHA = acompanhada('FALHA_INTEGRACAO', '2026-03-01T15:30:05Z');
const COM_NOVA_FALHA = acompanhada('FALHA_INTEGRACAO', '2026-03-01T15:30:40Z');
const EM_ANALISE = acompanhada('EM_ANALISE_PROLONGADA', '2026-03-01T15:30:05Z');
const TENTANDO = acompanhada('NOVA_TENTATIVA', '2026-03-01T15:30:05Z');

const PROBLEMA = 'Não conseguimos obter a resposta da Central de Convênios. '
  + 'Sua solicitação está salva, mas ainda não sabemos se foi aceita.';
const ORIENTACAO = 'Você pode tentar novamente agora ou voltar mais tarde. Não é preciso criar outra solicitação.';
const ANALISE = 'A Central ainda está analisando sua solicitação. Você pode verificar novamente agora ou mais tarde.';

// Os protocolos mostram na tela que a resposta chegou: só o "Tentando..." já aparece no envio.
const ACEITA: Operacao = { ...TENTANDO, protocolo: 'PROT-ACEITA' };
const CONSULTADA: Operacao = { ...TENTANDO, protocolo: 'PROT-CONSULTADA' };

const aceitar: Resposta = () => HttpResponse.json(ACEITA, { status: 202 });
const recusarFinalizada: Resposta = () =>
  responderProblema(409, { codigo: 'OPERACAO_FINALIZADA', detail: 'Texto do 409.' });

const obterBotao = () => screen.getByRole('button', { name: 'Tentar de novo' });
const buscarBotao = () => screen.findByRole('button', { name: 'Tentar de novo' });
const buscarTentando = () => screen.findByRole('button', { name: 'Tentando...' });

/** Responde na ordem dada e repete a última. Devolve os pedidos recebidos. */
function simularTentativa(...respostas: Resposta[]) {
  const pedidos: { caminho: string; tipo: string | null; corpo: unknown }[] = [];
  servidor.use(http.post('/api/operacoes/:id/tentativas', async ({ request }) => {
    const responder = respostas[Math.min(pedidos.length, respostas.length - 1)];
    pedidos.push({
      caminho: new URL(request.url).pathname,
      tipo: request.headers.get('Content-Type'),
      corpo: await request.json(),
    });
    return responder?.();
  }));
  return pedidos;
}

/** Resposta que só sai quando o teste manda. `chegou` avisa que o pedido está no servidor. */
function segurar(resposta: Resposta) {
  const pedido = Promise.withResolvers<void>();
  const liberacao = Promise.withResolvers<void>();
  return {
    chegou: pedido.promise,
    soltar: () => liberacao.resolve(),
    responder: async () => {
      pedido.resolve();
      await liberacao.promise;
      return resposta();
    },
  };
}

/** Dá tempo de a resposta solta chegar à tela, quando o esperado é que nada mude. */
const aguardarResposta = () => act(() => new Promise((resolver) => { setTimeout(resolver, 50); }));

async function abrir() {
  const roteador = renderizarAplicacao('/operacoes/OP-1');
  await screen.findByRole('heading', { name: 'Trilha' });
  return roteador;
}

describe('aviso de falha e nova tentativa', () => {
  afterEach(restaurarRelogio);

  describe('aviso', () => {
    it('CA-06.3: na falha, explica o problema e o que fazer, com a data da última tentativa', async () => {
      simularOperacao(responderOperacao(COM_FALHA));
      await abrir();

      expect(screen.getByText(PROBLEMA)).toBeVisible();
      expect(screen.getByText(ORIENTACAO)).toBeVisible();
      expect(screen.getByText('Última tentativa: 01/03/2026, 12:30:05')).toBeVisible();
      expect(obterBotao()).toBeEnabled();
    });

    it('fica acima dos dados da operação', async () => {
      simularOperacao(responderOperacao(COM_FALHA));
      await abrir();

      const posicao = screen.getByText(PROBLEMA).compareDocumentPosition(screen.getByText('Pendente'));
      expect(posicao & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
    });

    it('sem data da última tentativa, omite a linha', async () => {
      simularOperacao(responderOperacao(acompanhada('FALHA_INTEGRACAO', null)));
      await abrir();

      expect(screen.getByText(PROBLEMA)).toBeVisible();
      expect(screen.queryByText(/Última tentativa/)).not.toBeInTheDocument();
    });

    it('CA-06.9: na análise prolongada, traz o botão sem falar em falha', async () => {
      simularOperacao(responderOperacao(EM_ANALISE));
      await abrir();

      expect(screen.getByText(ANALISE)).toBeVisible();
      expect(obterBotao()).toBeEnabled();
      expect(screen.queryByText(/falha|Não conseguimos/i)).not.toBeInTheDocument();
      expect(screen.queryByText(/Última tentativa/)).not.toBeInTheDocument();
    });

    it('na nova tentativa, só o botão desabilitado', async () => {
      simularOperacao(responderOperacao(TENTANDO));
      await abrir();

      expect(await buscarTentando()).toBeDisabled();
      expect(screen.queryByText(PROBLEMA)).not.toBeInTheDocument();
    });

    it.each([['AUTOMATICO', PENDENTE], ['ENCERRADO', CONFIRMADA]])('em %s, não há aviso', async (_, operacao) => {
      simularOperacao(responderOperacao(operacao));
      await abrir();

      expect(screen.queryByRole('button')).not.toBeInTheDocument();
      expect(screen.queryByText(/Central/)).not.toBeInTheDocument();
    });

    it('CA-06.7: continua depois de recarregar a página', async () => {
      simularOperacao(responderOperacao(COM_FALHA));
      await abrir();
      cleanup();

      await abrir();

      expect(screen.getByText(PROBLEMA)).toBeVisible();
      expect(obterBotao()).toBeEnabled();
    });

    it('é anunciado: entra em uma região que já existia', async () => {
      const consulta = segurar(responderOperacao(COM_FALHA));
      simularOperacao(consulta.responder);
      renderizarAplicacao('/operacoes/OP-1');
      const regioes = screen.getAllByRole('status');

      consulta.soltar();

      const problema = await screen.findByText(PROBLEMA);
      expect(regioes.some((regiao) => regiao.isConnected && regiao.contains(problema))).toBe(true);
    });
  });

  describe('CA-06.8: clique', () => {
    it.each([['falha', COM_FALHA], ['análise prolongada', EM_ANALISE]])(
      'em %s, o clique duplo envia um só pedido', async (_, operacao) => {
        simularOperacao(responderOperacao(operacao));
        const tentativa = segurar(aceitar);
        const pedidos = simularTentativa(tentativa.responder);
        await abrir();

        const botao = obterBotao();
        fireEvent.click(botao);
        fireEvent.click(botao);

        expect(await buscarTentando()).toBeDisabled();
        tentativa.soltar();
        await screen.findByText('PROT-ACEITA');
        expect(pedidos).toEqual([
          { caminho: '/api/operacoes/OP-1/tentativas', tipo: 'application/json', corpo: {} },
        ]);
      },
    );

    it('depois de aceita, segue tentando até a nova falha, que traz a data nova', async () => {
      const relogio = simularRelogio();
      simularOperacao(
        responderOperacao(COM_FALHA), responderOperacao(CONSULTADA), responderOperacao(COM_NOVA_FALHA),
      );
      simularTentativa(aceitar);
      await abrir();
      await userEvent.click(obterBotao());
      await screen.findByText('PROT-ACEITA');
      expect(await buscarTentando()).toBeDisabled();

      await relogio.avancar(2000);
      await screen.findByText('PROT-CONSULTADA');
      expect(await buscarTentando()).toBeDisabled();

      await relogio.avancar(2000);
      expect(await screen.findByText('Última tentativa: 01/03/2026, 12:30:40')).toBeVisible();
      expect(screen.getByText(PROBLEMA)).toBeVisible();
      expect(obterBotao()).toBeEnabled();
    });

    it('a resposta da Central remove o aviso, sem perder o foco', async () => {
      const relogio = simularRelogio();
      simularOperacao(responderOperacao(COM_FALHA), responderOperacao(CONFIRMADA));
      simularTentativa(aceitar);
      await abrir();
      await userEvent.click(obterBotao());
      await screen.findByText('PROT-ACEITA');

      await relogio.avancar(2000);

      expect(await screen.findByText('Confirmada')).toBeVisible();
      expect(screen.queryByRole('button')).not.toBeInTheDocument();
      expect(document.body).not.toHaveFocus();
    });

    it('uma consulta anterior ao pedido, que responde depois, não desfaz o "Tentando..."', async () => {
      const relogio = simularRelogio();
      const consulta = segurar(responderOperacao(COM_FALHA));
      simularOperacao(responderOperacao(COM_FALHA), consulta.responder);
      simularTentativa(aceitar);
      await abrir();
      await relogio.avancar(2000);
      await consulta.chegou;
      await userEvent.click(obterBotao());
      await screen.findByText('PROT-ACEITA');

      consulta.soltar();
      await aguardarResposta();

      expect(screen.getByRole('button', { name: 'Tentando...' })).toBeDisabled();
    });

    it('a resposta do pedido não desfaz a decisão que já chegou', async () => {
      const relogio = simularRelogio();
      const tentativa = segurar(aceitar);
      simularOperacao(responderOperacao(COM_FALHA), responderOperacao(CONFIRMADA));
      simularTentativa(tentativa.responder);
      await abrir();
      await userEvent.click(obterBotao());
      await relogio.avancar(2000);
      await screen.findByText('Confirmada');
      expect(screen.queryByRole('button')).not.toBeInTheDocument();

      tentativa.soltar();
      await aguardarResposta();

      expect(screen.getByText('Confirmada')).toBeVisible();
    });

    it('quem sai e volta durante o envio continua vendo "Tentando..."', async () => {
      const volta = segurar(responderOperacao(COM_FALHA));
      const tentativa = segurar(aceitar);
      simularOperacao(responderOperacao(COM_FALHA), volta.responder);
      simularTentativa(tentativa.responder);
      const roteador = await abrir();
      await userEvent.click(obterBotao());
      await tentativa.chegou;

      await roteador.navigate('/autorizacoes');
      await screen.findByRole('heading', { level: 1, name: /autorização/i });
      await roteador.navigate('/operacoes/OP-1');

      expect(await buscarTentando()).toBeDisabled();
      // Se o teste terminasse antes, a consulta gastaria a primeira resposta do teste seguinte.
      await volta.chegou;
    });
  });

  describe('erro do clique', () => {
    it.each<[string, Resposta, string]>([
      ['500', () => responderProblema(500, { codigo: 'ERRO_INTERNO', detail: 'Erro inesperado.' }), 'Erro inesperado.'],
      ['servidor desligado', () => HttpResponse.error(), MENSAGEM_SERVIDOR_INACESSIVEL],
      ['erro sem explicação', () => new HttpResponse('<html>', { status: 502 }), MENSAGEM_SERVIDOR_INACESSIVEL],
    ])('%s: explica, libera o botão e o novo clique funciona', async (_, falha, mensagem) => {
      simularOperacao(responderOperacao(COM_FALHA));
      const pedidos = simularTentativa(falha, aceitar);
      await abrir();

      await userEvent.click(obterBotao());

      expect(await screen.findByRole('alert')).toHaveTextContent(mensagem);
      expect(screen.getByText(PROBLEMA)).toBeVisible();
      await userEvent.click(await buscarBotao());
      await screen.findByText('PROT-ACEITA');
      expect(await buscarTentando()).toBeDisabled();
      expect(screen.queryByRole('alert')).not.toBeInTheDocument();
      expect(pedidos).toHaveLength(2);
    });

    describe('ao sair da tela', () => {
      const falhar: Resposta = () => responderProblema(500, { codigo: 'ERRO_INTERNO', detail: 'Erro inesperado.' });

      const sair = async (roteador: Awaited<ReturnType<typeof abrir>>) => {
        await act(() => roteador.navigate('/autorizacoes'));
        await screen.findByRole('heading', { level: 1, name: /autorização/i });
      };

      it('se o envio falha depois da volta, explica e libera o botão', async () => {
        const volta = segurar(responderOperacao(COM_FALHA));
        const tentativa = segurar(falhar);
        simularOperacao(responderOperacao(COM_FALHA), volta.responder);
        simularTentativa(tentativa.responder);
        const roteador = await abrir();
        await userEvent.click(obterBotao());
        await tentativa.chegou;
        await sair(roteador);
        await act(() => roteador.navigate('/operacoes/OP-1'));
        await buscarTentando();
        await volta.chegou;

        tentativa.soltar();

        expect(await screen.findByRole('alert')).toHaveTextContent('Erro inesperado.');
        expect(obterBotao()).toBeEnabled();
      });

      it('se o envio falha antes da volta, explica', async () => {
        const volta = segurar(responderOperacao(COM_FALHA));
        const tentativa = segurar(falhar);
        simularOperacao(responderOperacao(COM_FALHA), volta.responder);
        simularTentativa(tentativa.responder);
        const roteador = await abrir();
        await userEvent.click(obterBotao());
        await tentativa.chegou;
        await sair(roteador);
        tentativa.soltar();
        await aguardarResposta();

        await act(() => roteador.navigate('/operacoes/OP-1'));

        expect(await screen.findByRole('alert')).toHaveTextContent('Erro inesperado.');
        expect(obterBotao()).toBeEnabled();
        await volta.chegou;
      });

      it('o erro já visto não reaparece', async () => {
        const volta = segurar(responderOperacao(COM_FALHA));
        simularOperacao(responderOperacao(COM_FALHA), volta.responder);
        simularTentativa(falhar);
        const roteador = await abrir();
        await userEvent.click(obterBotao());
        await screen.findByRole('alert');
        await sair(roteador);

        await act(() => roteador.navigate('/operacoes/OP-1'));

        expect(await buscarBotao()).toBeEnabled();
        expect(screen.queryByRole('alert')).not.toBeInTheDocument();
        await volta.chegou;
      });

      it('o envio e o erro de uma operação não aparecem em outra', async () => {
        const tentativa = segurar(falhar);
        simularOperacao(responderOperacao(COM_FALHA), responderOperacao({ ...COM_FALHA, id: 'OP-2' }));
        simularTentativa(tentativa.responder);
        const roteador = await abrir();
        await userEvent.click(obterBotao());
        await tentativa.chegou;

        await act(() => roteador.navigate('/operacoes/OP-2'));
        await screen.findByText('OP-2');
        expect(obterBotao()).toBeEnabled();
        tentativa.soltar();
        await aguardarResposta();

        expect(screen.queryByRole('alert')).not.toBeInTheDocument();
      });
    });

    it('o erro não reaparece se, mesmo assim, a tentativa aconteceu e falhou', async () => {
      const relogio = simularRelogio();
      simularOperacao(responderOperacao(COM_FALHA), responderOperacao(TENTANDO), responderOperacao(COM_NOVA_FALHA));
      simularTentativa(() => HttpResponse.error());
      await abrir();
      await userEvent.click(obterBotao());
      await screen.findByRole('alert');

      await relogio.avancar(2000);
      await buscarTentando();
      expect(screen.queryByRole('alert')).not.toBeInTheDocument();

      await relogio.avancar(2000);
      await buscarBotao();
      expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    });

    it('409: busca o detalhe de novo, sem mostrar erro nem esperar a próxima consulta', async () => {
      simularRelogio(); // Parado: só a busca pedida traz a decisão.
      simularOperacao(responderOperacao(COM_FALHA), responderOperacao(CONFIRMADA));
      simularTentativa(recusarFinalizada);
      await abrir();

      await userEvent.click(obterBotao());

      expect(await screen.findByText('Confirmada')).toBeVisible();
      expect(screen.queryByRole('button')).not.toBeInTheDocument();
      expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    });

    it('409 seguido de falha na busca: não mostra o erro do clique', async () => {
      simularRelogio();
      simularOperacao(responderOperacao(COM_FALHA), () => HttpResponse.error());
      simularTentativa(recusarFinalizada);
      await abrir();

      await userEvent.click(obterBotao());

      expect(await screen.findByText(/^Não foi possível atualizar/)).toBeVisible();
      expect(await buscarBotao()).toBeEnabled();
      expect(screen.queryByRole('alert')).not.toBeInTheDocument();
      expect(screen.queryByText('Texto do 409.')).not.toBeInTheDocument();
    });
  });
});
