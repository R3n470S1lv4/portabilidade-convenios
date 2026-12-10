# Defeitos: demanda inteira (T-01 a T-14)

Teste inicial de 10/12/2026, branch `docs/testes-funcionais`, commit `8e04297`. Reteste 1 no mesmo dia, commit `a649a13`. Relatório completo: `2026-12-10-demanda-inteira.html`.

## DEF-01 Trilha mostra ao operador o nome de uma classe Java
- **Severidade**: Baixa · **Situação**: corrigido (confirmado no reteste 1) · **Requisito**: CA-06.6 (cenário CT-50) · **Responsável**: `dev-java`
- **Passos**: 1. Autorize um beneficiário e crie uma operação. 2. Faça a conexão com a Central cair no envio do pedido (a Central aceita a conexão e a fecha sem responder). 3. Abra o detalhe da operação e veja a trilha.
- **Esperado**: "qualquer erro, quando exibido, [...] em português e sem detalhe técnico interno".
- **Obtido no teste inicial**: a trilha mostra `erro de rede (IOException)`. Ocorreu nas 2 execuções.
- **Hipótese**: `ClienteCentral.falhaDeComunicacao` (linha 102) põe o nome da classe da exceção no `detalhe` do evento, que a API devolve e a tela exibe. O `docs/implementacao/T-04.md` cita a escolha, para diagnóstico.
- **Decisão do usuário**: "HTTP 503" e os demais códigos HTTP podem continuar na trilha.
- **Histórico**: teste inicial (`8e04297`), falhou; reteste 1 (`a649a13`), **passou**: com a conexão caindo ou recusada, a trilha mostra só `erro de rede`. Os outros tipos de falha (indisponibilidade, timeout e resposta inesperada) seguem corretos.
