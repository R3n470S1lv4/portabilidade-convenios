# Defeitos: Docker (T-15)

Teste inicial de 10/12/2026, branch `feature/docker`, commit `8fde34d`. Relatório completo: `2026-12-10-docker.html`. O DEF-01 é do relatório anterior e está corrigido.

## DEF-02 Ao parar o backend no Docker, a tela pode ficar até 60 s sem avisar
- **Severidade**: Baixa · **Situação**: aberto · **Requisito**: T15-09, tela com o backend parado, a pedido do usuário (cenário CT-87) · **Responsável**: `dev-java`
- **Passos**: 1. `docker compose up -d` e abra o painel. 2. `docker compose stop backend`. 3. Um segundo depois, abra ou recarregue o painel.
- **Esperado**: em poucos segundos, "Não foi possível acessar o servidor. Tente novamente.", como já ocorre fora dessa janela.
- **Obtido**: pedidos feitos nos primeiros 2 s depois do comando ficam de 14 a 60 s sem resposta (502 ou 504), em 4 de 4 paradas. O painel mostrou só "Carregando as operações..." por 39 s (4 de 4); o detalhe já aberto não avisou nada em 10 s (2 de 5). Nada se perde, e a tela se recupera quando o backend volta. Não ocorreu em `restart` nem em `up --force-recreate` (2 vezes cada).
- **Hipótese**: em `docker/nginx.conf`, o Nginx guarda o IP do backend por 2 s (`resolver ... valid=2s`) e, nesse intervalo, tenta conectar a um contêiner que já não existe. O `proxy_connect_timeout`, não definido, vale 60 s por padrão.
- **Dúvida para o usuário**: o README já declara que as chamadas da tela não têm tempo limite. Corrigir mesmo assim?
