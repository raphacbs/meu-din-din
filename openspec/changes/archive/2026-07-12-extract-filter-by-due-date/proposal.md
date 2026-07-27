## Why

O extrato hoje filtra e ordena pelo campo `transactionDate`, mas o usuário consulta o período financeiro pela data de vencimento. Isso faz com que lançamentos com `dueDate` no intervalo solicitado fiquem de fora (ou entrem no período errado) quando a data da transação é diferente do vencimento.

## What Changes

- **BREAKING**: o endpoint de extrato (`GET /api/transactions/extract` e o SDUI equivalente) passa a filtrar e ordenar por `dueDate` em vez de `transactionDate`.
- Os headers `X-From-Date` / `X-To-Date` passam a delimitar o intervalo de vencimento.
- Transações sem `dueDate` usam `transactionDate` como data efetiva de filtro/ordenação (fallback), para não sumirem do extrato.
- Documentação/contrato da API e testes de integração do extrato são atualizados para refletir o novo critério.

## Capabilities

### New Capabilities

<!-- Nenhuma — o comportamento é extensão do domínio de transações existente. -->

### Modified Capabilities

- `transactions-core`: o extrato passa a usar data de vencimento (`dueDate`) como referência de período e ordenação, com fallback para `transactionDate` quando o vencimento for nulo.

## Impact

- `TransactionRepository.findExtractForUser` (query JPQL)
- `TransactionService.extract` (semântica do intervalo; defaults de 30 dias permanecem)
- `TransactionController` REST e SDUI de extrato (mesma service)
- Testes de integração/unidade do extrato
- Clientes (web/app) que montam o período do extrato: passam a interpretar o intervalo como vencimento
