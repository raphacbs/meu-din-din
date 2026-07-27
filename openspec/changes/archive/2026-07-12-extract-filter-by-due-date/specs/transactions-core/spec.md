## ADDED Requirements

### Requirement: Extrato filtrado por data de vencimento
O sistema MUST retornar o extrato de transações do usuário autenticado filtrando e ordenando pela data efetiva de vencimento no intervalo informado. A data efetiva MUST ser `dueDate` quando presente; quando `dueDate` for nulo, o sistema MUST usar `transactionDate` como fallback. O sistema MUST aceitar o intervalo via headers `X-From-Date` e `X-To-Date` e, quando omitidos, MUST usar o padrão dos últimos 30 dias até a data atual (inclusivos).

#### Scenario: Filtra pelo vencimento no intervalo
- **WHEN** o usuario autenticado consulta o extrato com `X-From-Date` e `X-To-Date` e possui transacoes cuja `dueDate` esta dentro do intervalo, independentemente de `transactionDate` estar fora
- **THEN** o sistema inclui essas transacoes no extrato e as ordena pela data efetiva de vencimento em ordem decrescente

#### Scenario: Exclui vencimento fora do intervalo
- **WHEN** o usuario autenticado consulta o extrato com um intervalo e possui uma transacao com `dueDate` fora do intervalo, mesmo que `transactionDate` esteja dentro
- **THEN** o sistema nao inclui essa transacao no resultado do extrato

#### Scenario: Fallback quando vencimento e nulo
- **WHEN** o usuario autenticado consulta o extrato e possui uma transacao sem `dueDate` cuja `transactionDate` esta no intervalo
- **THEN** o sistema inclui essa transacao no extrato usando `transactionDate` como data efetiva

#### Scenario: Defaults de periodo
- **WHEN** o usuario autenticado consulta o extrato sem enviar `X-From-Date` nem `X-To-Date`
- **THEN** o sistema aplica o intervalo da data atual menos 30 dias ate a data atual, inclusive, sobre a data efetiva de vencimento
