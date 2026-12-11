# Defeitos: Docker (T-15)

Teste inicial de 10/12/2026, branch `feature/docker`, commit `8fde34d`. Reteste 1 em 11/12/2026, commit `d29fbda`. Relatório completo: `2026-12-10-docker.html`. O DEF-01 é do relatório anterior e está corrigido.

## DEF-02 Ao parar o backend no Docker, a tela pode ficar até 60 s sem avisar
- **Severidade**: Baixa · **Situação**: corrigido (confirmado no reteste 1) · **Requisito**: T15-09, tela com o backend parado, a pedido do usuário (cenário CT-87) · **Responsável**: `dev-java`
- **Passos**: 1. `docker compose up -d` e abra o painel. 2. `docker compose stop backend`. 3. Um segundo depois, abra ou recarregue o painel.
- **Esperado**: em poucos segundos, "Não foi possível acessar o servidor. Tente novamente.", como já ocorre fora dessa janela.
- **Obtido no teste inicial**: pedidos feitos nos primeiros 2 s depois do comando ficam de 14 a 60 s sem resposta (502 ou 504), em 4 de 4 paradas. O painel mostrou só "Carregando as operações..." por 39 s (4 de 4); o detalhe já aberto não avisou nada em 10 s (2 de 5). Nada se perde, e a tela se recupera quando o backend volta. Não ocorreu em `restart` nem em `up --force-recreate` (2 vezes cada).
- **Hipótese**: em `docker/nginx.conf`, o Nginx guarda o IP do backend por 2 s (`resolver ... valid=2s`) e, nesse intervalo, tenta conectar a um contêiner que já não existe. O `proxy_connect_timeout`, não definido, vale 60 s por padrão.
- **Histórico**: teste inicial (`8fde34d`), falhou; reteste 1 (`d29fbda`), **passou**. Em 12 paradas, a maior espera de um pedido foi de 2,0 s. O painel aberto logo após a parada avisou em até 2,1 s (8 de 8); o detalhe já aberto, em até 4,0 s (12 de 12). A tela se recuperou sozinha ao religar, com e sem troca de IP. Regressão sem falhas: outro `Host` (421), reinício, backend morto e respostas lentas da API.
